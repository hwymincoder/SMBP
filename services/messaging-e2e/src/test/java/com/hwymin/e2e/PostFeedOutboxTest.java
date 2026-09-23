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

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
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

/**
 * post-service (producer) và feed-service (consumer) chạy như hai ứng dụng thật, chung một Postgres (hai database
 * postdb/feeddb) và một Kafka. Test chỉ đi qua cổng công khai: HTTP vào post-service, SQL và Kafka để quan sát.
 */
@TestMethodOrder(MethodOrderer.MethodName.class)
class PostFeedOutboxTest {

	static final String TOPIC = "post.post.created.v1";
	static final Duration TIMEOUT = Duration.ofMinutes(10);

	// UUID cố định trùng với dữ liệu mẫu trong V1__feed.sql: u1 có hai follower là u2 và u3.
	static final UUID U1 = UUID.fromString("11111111-1111-1111-1111-111111111111");
	static final UUID U2 = UUID.fromString("22222222-2222-2222-2222-222222222222");
	static final UUID U3 = UUID.fromString("33333333-3333-3333-3333-333333333333");

	static PostgreSQLContainer postgres;
	static KafkaContainer kafka;
	static ConfigurableApplicationContext postApp;
	static ConfigurableApplicationContext feedApp;
	static JdbcTemplate postDb;
	static JdbcTemplate feedDb;
	static int postPort;

	static final HttpClient http = HttpClient.newHttpClient();
	static final JsonMapper json = JsonMapper.builder().build();

	@BeforeAll
	static void startInfrastructureAndApplications() throws Exception {
		// Chạy đúng script khởi tạo mà docker/compose.infra.yml mount, để script đó cũng được kiểm chứng.
		Path initScript = Path.of("..", "..", "docker", "initdb", "01-create-service-databases.sql").toAbsolutePath()
				.normalize();
		assertThat(initScript).exists();
		postgres = new PostgreSQLContainer("postgres:16-alpine").withCopyFileToContainer(
				MountableFile.forHostPath(initScript), "/docker-entrypoint-initdb.d/01-create-service-databases.sql");
		kafka = new KafkaContainer("apache/kafka:4.1.2");
		postgres.start();
		kafka.start();

		// Một partition: các bài kiểm tra dựa vào thứ tự FIFO của topic (xem t2_...).
		try (AdminClient admin = AdminClient.create(Map.of("bootstrap.servers", kafka.getBootstrapServers()))) {
			admin.createTopics(List.of(new NewTopic(TOPIC, 1, (short) 1))).all().get();
		}

		postApp = startApplication(PostServiceApplication.class, "post-service", "postdb",
				// T3 cần ép lỗi sau khi ghi outbox. OutboxRecorder khai báo @ConditionalOnMissingBean nên bản này thay được.
				context -> ((GenericApplicationContext) context).registerBean(FailAfterInsertOutboxRecorder.class),
				"--hwymin.outbox.poll-interval=PT0.2S");
		// Boot tự gắn bean RecordInterceptor vào listener container: dùng để QUAN SÁT việc giao message (xem t2_...).
		feedApp = startApplication(FeedServiceApplication.class, "feed-service", "feeddb",
				context -> ((GenericApplicationContext) context).registerBean(DeliveryProbe.class));

		postPort = Integer.parseInt(postApp.getEnvironment().getProperty("local.server.port"));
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

	// ------------------------------------------------------------------------------------------------ T1

	@Test
	void t1_postIsFannedOutToFollowersAndOutboxEventIsPublished() throws Exception {
		UUID postId = createPost(U1, "hello followers");

		await().atMost(TIMEOUT).untilAsserted(() -> assertThat(
				feedDb.queryForList("select user_id from feed_entry where post_id = ?", UUID.class, postId))
				.containsExactlyInAnyOrder(U2, U3));
		await().atMost(TIMEOUT).untilAsserted(() -> assertThat(postDb.queryForObject(
				"select count(*) from outbox_event where aggregate_id = ? and published_at is not null and attempts = 0",
				Long.class, postId.toString())).isEqualTo(1L));
	}

	// ------------------------------------------------------------------------------------------------ T2

	@Test
	void t2_redeliveredEventIsProcessedOnlyOnce() throws Exception {
		UUID postId = createPost(U1, "delivered twice");
		await().atMost(TIMEOUT).untilAsserted(() -> assertThat(
				feedDb.queryForList("select user_id from feed_entry where post_id = ?", UUID.class, postId))
				.containsExactlyInAnyOrder(U2, U3));

		ConsumerRecord<String, String> original = awaitRecordFor(postId);
		// Khoá partition phải là authorId (không phải id bài viết), để post cùng tác giả giữ thứ tự.
		assertThat(original.key()).isEqualTo(U1.toString());
		UUID eventId = UUID.fromString(json.readTree(original.value()).path("eventId").asString());

		// Bắn lại Y NGUYÊN message (cùng eventId), như khi Kafka giao lại hoặc publisher gửi lại sau sự cố.
		try (KafkaProducer<String, String> producer = new KafkaProducer<>(Map.of(
				ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, kafka.getBootstrapServers(),
				ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class,
				ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class))) {
			producer.send(new ProducerRecord<>(TOPIC, original.key(), original.value())).get();
		}

		// Không có gì thay đổi khi bản trùng bị bỏ qua, nên không có gì để chờ. Dùng "mốc chặn": một post của tác giả
		// không có follower, gửi SAU bản trùng. Topic một partition là FIFO, nên khi consumed_event của mốc xuất hiện
		// thì bản trùng chắc chắn đã được xử lý xong. (Mốc không có follower nên không làm đổi số feed_entry.)
		UUID sentinelPostId = createPost(UUID.randomUUID(), "barrier: sent after the duplicate");
		UUID sentinelEventId = postDb.queryForObject("select id from outbox_event where aggregate_id = ?", UUID.class,
				sentinelPostId.toString());
		await().atMost(TIMEOUT).untilAsserted(() -> assertThat(feedDb.queryForObject(
				"select count(*) from consumed_event where event_id = ?", Long.class, sentinelEventId)).isEqualTo(1L));

		assertThat(feedDb.queryForObject("select count(*) from feed_entry where post_id = ?", Long.class, postId))
				.isEqualTo(2L);
		assertThat(feedDb.queryForObject("select count(*) from consumed_event where event_id = ?", Long.class,
				eventId)).isEqualTo(1L);

		// Số dòng DB đúng chưa đủ: nếu không có InboxGuard, bản trùng vẫn bị khoá chính của feed_entry chặn và DB vẫn
		// đúng, chỉ khác là listener báo lỗi. Nên kiểm tra thêm: bản trùng ĐÃ tới listener và được xử lý KHÔNG lỗi.
		assertThat(DeliveryProbe.failures.get()).as("the duplicate must be skipped by the inbox, not fail").isZero();
		assertThat(DeliveryProbe.succeeded.stream().filter(original.value()::equals).count())
				.as("the duplicate must really be delivered to the listener").isEqualTo(2L);
	}

	// ------------------------------------------------------------------------------------------------ T3

	@Test
	void t3_failureAfterOutboxInsertRollsBackBothPostAndOutbox() {
		// Tác giả riêng của test này để đếm theo tác giả, không lẫn dữ liệu của các test khác trong cùng database.
		UUID author = UUID.randomUUID();

		FailAfterInsertOutboxRecorder.armed = true;
		try {
			assertThatThrownBy(() -> postApp.getBean(CreatePostUseCase.class).create(author, "must be rolled back"))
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

	// ------------------------------------------------------------------------------------------------ T4

	@Test
	void t4_eachServiceOwnsOnlyItsOwnTables() {
		assertThat(tables(postDb)).containsExactlyInAnyOrder("post", "outbox_event", "flyway_schema_history");
		assertThat(tables(feedDb)).containsExactlyInAnyOrder("follower", "feed_entry", "consumed_event", "blocked_user",
				"flyway_schema_history");
	}

	// ------------------------------------------------------------------------------------------------ helpers

	/**
	 * Ghi outbox rồi ném lỗi, MỖI KHI được bật. Flush trước khi ném để hai câu INSERT (post và outbox_event) thật sự
	 * đã chạy trong transaction; nếu không, lỗi xảy ra trước khi có gì được ghi và test qua một cách vô nghĩa.
	 */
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

	/** Ghi lại mỗi message listener của feed-service xử lý xong, và mỗi lần nó ném lỗi. */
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
		// Cả hai service đều có application.yml ở gốc classpath; khi chung một classpath chỉ file đầu tiên thắng. Nên
		// trỏ thẳng tới file của từng service: test vẫn chạy bằng cấu hình thật của service, chỉ ghi đè hạ tầng.
		Path config = Path.of("..", module, "src", "main", "resources", "application.yml").toAbsolutePath()
				.normalize();
		assertThat(config).exists();

		List<String> arguments = new ArrayList<>(List.of(
				"--spring.config.location=" + config.toUri(),
				"--spring.cloud.config.enabled=false",
				// Classpath test có Camunda starter (do workflow-orchestrator); hai service này không dùng Zeebe.
				"--camunda.client.enabled=false",
				// Test tự đủ (Testcontainers), không cần eureka-server thật đang chạy; tắt để tránh log ồn / chờ
				// timeout kết nối khi máy chạy test không có Docker infra group.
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

	static UUID createPost(UUID authorId, String content) throws Exception {
		HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + postPort + "/posts"))
				.header("Content-Type", "application/json")
				.POST(HttpRequest.BodyPublishers
						.ofString("{\"authorId\":\"%s\",\"content\":\"%s\"}".formatted(authorId, content)))
				.build();
		HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
		assertThat(response.statusCode()).as(response.body()).isEqualTo(201);
		return UUID.fromString(json.readTree(response.body()).path("postId").asString());
	}

	/** Đọc topic từ đầu bằng một group riêng (không ảnh hưởng feed-service) để lấy đúng message của bài viết này. */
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
