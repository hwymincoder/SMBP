package com.hwymin.e2e;

import com.hwymin.feed.FeedServiceApplication;
import com.hwymin.messaging.event.EventCodec;
import com.hwymin.messaging.outbox.OutboxEvent;
import com.hwymin.messaging.outbox.OutboxEventRepository;
import com.hwymin.messaging.outbox.OutboxRecorder;
import com.hwymin.post.PostServiceApplication;
import com.hwymin.post.application.usecase.CreatePostUseCase;
import jakarta.persistence.EntityManager;
import org.apache.kafka.clients.admin.AdminClient;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.support.GenericApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.kafka.listener.RecordInterceptor;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.MountableFile;
import tools.jackson.databind.json.JsonMapper;

import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;

@TestMethodOrder(MethodOrderer.MethodName.class)
class PostFeedOutboxTest {

	static final String TOPIC = "post.post.created.v1";
	static final Duration TIMEOUT = Duration.ofMinutes(10);

	static final UUID U1 = UUID.fromString("11111111-1111-1111-1111-111111111111");
	static final UUID U2 = UUID.fromString("22222222-2222-2222-2222-222222222222");
	static final UUID U3 = UUID.fromString("33333333-3333-3333-3333-333333333333");

	static PostgreSQLContainer postgres;
	static KafkaContainer kafka;
	static ConfigurableApplicationContext postApp;
	static ConfigurableApplicationContext feedApp;
	static JdbcTemplate postDb;
	static JdbcTemplate feedDb;

	static final JsonMapper json = JsonMapper.builder().build();

	@BeforeAll
	static void startInfrastructureAndApplications() throws Exception {
		Path initScript = Path.of("..", "..", "docker", "initdb", "01-create-service-databases.sql").toAbsolutePath()
				.normalize();
		assertThat(initScript).exists();
		postgres = new PostgreSQLContainer("postgres:16-alpine").withCopyFileToContainer(
				MountableFile.forHostPath(initScript), "/docker-entrypoint-initdb.d/01-create-service-databases.sql");
		kafka = new KafkaContainer("apache/kafka:4.1.2");
		postgres.start();
		kafka.start();

		try (AdminClient admin = AdminClient.create(Map.of("bootstrap.servers", kafka.getBootstrapServers()))) {
			admin.createTopics(List.of(new NewTopic(TOPIC, 1, (short) 1))).all().get();
		}

		postApp = startApplication(PostServiceApplication.class, "post-service", "postdb",
				context -> ((GenericApplicationContext) context).registerBean(FailAfterInsertOutboxRecorder.class),
				"--hwymin.outbox.poll-interval=PT0.2S");
		feedApp = startApplication(FeedServiceApplication.class, "feed-service", "feeddb",
				context -> ((GenericApplicationContext) context).registerBean(DeliveryProbe.class));

		postDb = jdbc("postdb");
		feedDb = jdbc("feeddb");
	}

	@AfterAll
	static void stop() {
		if (feedApp != null) {
			feedApp.close();
		}
		if (postApp != null) {
			postApp.close();
		}
		if (kafka != null) {
			kafka.stop();
		}
		if (postgres != null) {
			postgres.stop();
		}
	}

	@Test
	void t1_postIsFannedOutToFollowersAndOutboxEventIsPublished() throws Exception {
		UUID postId = createPost(U1, "hello followers");

		await().atMost(TIMEOUT).untilAsserted(() -> assertThat(
				feedDb.queryForList("select user_id from feed_entry where post_id = ?", UUID.class, postId))
				.containsExactlyInAnyOrder(U1, U2, U3));
		await().atMost(TIMEOUT).untilAsserted(() -> assertThat(postDb.queryForObject(
				"select count(*) from outbox_event where aggregate_id = ? and published_at is not null and attempts = 0",
				Long.class, postId.toString())).isEqualTo(1L));
	}

	@Test
	void t2_redeliveredEventIsProcessedOnlyOnce() throws Exception {
		UUID postId = createPost(U1, "delivered twice");
		await().atMost(TIMEOUT).untilAsserted(() -> assertThat(
				feedDb.queryForList("select user_id from feed_entry where post_id = ?", UUID.class, postId))
				.containsExactlyInAnyOrder(U1, U2, U3));

		ConsumerRecord<String, String> original = awaitRecordFor(postId);
		assertThat(original.key()).isEqualTo(U1.toString());
		UUID eventId = UUID.fromString(json.readTree(original.value()).path("eventId").asString());

		try (KafkaProducer<String, String> producer = new KafkaProducer<>(Map.of(
				ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, kafka.getBootstrapServers(),
				ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class,
				ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class))) {
			producer.send(new ProducerRecord<>(TOPIC, original.key(), original.value())).get();
		}

		UUID sentinelPostId = createPost(UUID.randomUUID(), "barrier: sent after the duplicate");
		UUID sentinelEventId = postDb.queryForObject("select id from outbox_event where aggregate_id = ?", UUID.class,
				sentinelPostId.toString());
		await().atMost(TIMEOUT).untilAsserted(() -> assertThat(feedDb.queryForObject(
				"select count(*) from consumed_event where event_id = ?", Long.class, sentinelEventId)).isEqualTo(1L));

		assertThat(feedDb.queryForObject("select count(*) from feed_entry where post_id = ?", Long.class, postId))
				.isEqualTo(3L);
		assertThat(feedDb.queryForObject("select count(*) from consumed_event where event_id = ?", Long.class,
				eventId)).isEqualTo(1L);

		assertThat(DeliveryProbe.failures.get()).as("the duplicate must be skipped by the inbox, not fail").isZero();
		assertThat(DeliveryProbe.succeeded.stream().filter(original.value()::equals).count())
				.as("the duplicate must really be delivered to the listener").isEqualTo(2L);
	}

	@Test
	void t3_failureAfterOutboxInsertRollsBackBothPostAndOutbox() {
		UUID author = UUID.randomUUID();

		FailAfterInsertOutboxRecorder.armed = true;
		try {
			assertThatThrownBy(() -> postApp.getBean(CreatePostUseCase.class).create(author, "must be rolled back", "PUBLIC",
					List.of()))
					.hasMessageContaining("simulated failure");
		}
		finally {
			FailAfterInsertOutboxRecorder.armed = false;
		}

		assertThat(postDb.queryForObject("select count(*) from post where author_id = ?", Long.class, author))
				.isZero();
		assertThat(postDb.queryForObject("select count(*) from outbox_event where partition_key = ?", Long.class,
				author.toString())).isZero();
	}

	@Test
	void t4_eachServiceOwnsOnlyItsOwnTables() {
		assertThat(tables(postDb)).containsExactlyInAnyOrder("post", "media", "post_media", "story", "story_media",
				"outbox_event", "flyway_schema_history");
		assertThat(tables(feedDb)).containsExactlyInAnyOrder("follower", "feed_entry", "feed_backfill_job",
				"system_feed_entry", "blocked_pair", "consumed_event", "flyway_schema_history");
	}

	public static class FailAfterInsertOutboxRecorder extends OutboxRecorder {

		static volatile boolean armed;

		private final EntityManager entityManager;

		public FailAfterInsertOutboxRecorder(OutboxEventRepository repository, EventCodec codec,
				EntityManager entityManager) {
			super(repository, codec);
			this.entityManager = entityManager;
		}

		@Override
		public OutboxEvent record(String aggregateType, String aggregateId, String eventType, String partitionKey,
				Object payload) {
			OutboxEvent saved = super.record(aggregateType, aggregateId, eventType, partitionKey, payload);
			if (armed) {
				entityManager.flush();
				throw new IllegalStateException("simulated failure after outbox insert");
			}
			return saved;
		}
	}

	public static class DeliveryProbe implements RecordInterceptor<Object, Object> {

		static final List<Object> succeeded = new CopyOnWriteArrayList<>();
		static final AtomicInteger failures = new AtomicInteger();

		@Override
		public ConsumerRecord<Object, Object> intercept(ConsumerRecord<Object, Object> record,
				Consumer<Object, Object> consumer) {
			return record;
		}

		@Override
		public void success(ConsumerRecord<Object, Object> record, Consumer<Object, Object> consumer) {
			succeeded.add(record.value());
		}

		@Override
		public void failure(ConsumerRecord<Object, Object> record, Exception exception,
				Consumer<Object, Object> consumer) {
			failures.incrementAndGet();
		}
	}

	static ConfigurableApplicationContext startApplication(Class<?> application, String module, String database,
			ApplicationContextInitializer<ConfigurableApplicationContext> initializer, String... extraArguments) {
		Path config = Path.of("..", module, "src", "main", "resources", "application.yml").toAbsolutePath()
				.normalize();
		assertThat(config).exists();

		List<String> arguments = new ArrayList<>(List.of(
				"--spring.config.location=" + config.toUri(),
				"--spring.cloud.config.enabled=false",
				"--camunda.client.enabled=false",
				"--eureka.client.enabled=false",
				"--server.port=0",
				"--spring.datasource.url=jdbc:postgresql://" + postgres.getHost() + ":" + postgres.getMappedPort(5432)
						+ "/" + database,
				"--spring.datasource.username=" + postgres.getUsername(),
				"--spring.datasource.password=" + postgres.getPassword(),
				"--spring.kafka.bootstrap-servers=" + kafka.getBootstrapServers(),
				"--logging.level.root=WARN",
				"--logging.level.com.hwymin=INFO"));
		arguments.addAll(List.of(extraArguments));

		SpringApplicationBuilder builder = new SpringApplicationBuilder(application).web(WebApplicationType.SERVLET);
		if (initializer != null) {
			builder.initializers(initializer);
		}
		return builder.run(arguments.toArray(String[]::new));
	}

	static JdbcTemplate jdbc(String database) {
		return new JdbcTemplate(new DriverManagerDataSource(
				"jdbc:postgresql://" + postgres.getHost() + ":" + postgres.getMappedPort(5432) + "/" + database,
				postgres.getUsername(), postgres.getPassword()));
	}

	static Set<String> tables(JdbcTemplate db) {
		return db.queryForList("select table_name from information_schema.tables where table_schema = 'public'",
				String.class).stream().collect(Collectors.toSet());
	}

	static UUID createPost(UUID authorId, String content) {
		return postApp.getBean(CreatePostUseCase.class).create(authorId, content, "PUBLIC", List.of()).post().getId();
	}

	static ConsumerRecord<String, String> awaitRecordFor(UUID postId) {
		try (KafkaConsumer<String, String> consumer = new KafkaConsumer<>(Map.of(
				ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, kafka.getBootstrapServers(),
				ConsumerConfig.GROUP_ID_CONFIG, "probe-" + UUID.randomUUID(),
				ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest",
				ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class,
				ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class))) {
			consumer.subscribe(List.of(TOPIC));
			long deadline = System.nanoTime() + TIMEOUT.toNanos();
			while (System.nanoTime() < deadline) {
				for (ConsumerRecord<String, String> record : consumer.poll(Duration.ofMillis(500))) {
					if (postId.toString().equals(json.readTree(record.value()).path("aggregateId").asString())) {
						return record;
					}
				}
			}
		}
		throw new AssertionError("no Kafka record for post " + postId + " within " + TIMEOUT);
	}
}
