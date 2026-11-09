package com.hwymin.e2e;

import com.hwymin.orchestrator.WorkflowOrchestratorApplication;
import com.hwymin.feed.FeedServiceApplication;
import com.hwymin.messaging.event.EventCodec;
import com.hwymin.messaging.event.EventEnvelope;
import com.hwymin.post.PostServiceApplication;
import com.hwymin.post.application.usecase.CreatePostUseCase;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.kafka.clients.admin.AdminClient;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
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
import org.springframework.web.filter.OncePerRequestFilter;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.lifecycle.Startable;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.MountableFile;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class FriendBackfillWorkflowTest {

	static final String TOPIC = "friend.friendship.created.v1";
	static final String PROCESS_ID = "friend-backfill";
	static final Duration TIMEOUT = Duration.ofSeconds(60);

	static PostgreSQLContainer postgres;
	static KafkaContainer kafka;
	static GenericContainer<?> camunda;
	static ConfigurableApplicationContext postApp;
	static ConfigurableApplicationContext feedApp;
	static ConfigurableApplicationContext orchestratorApp;
	static JdbcTemplate postDb;
	static JdbcTemplate feedDb;
	static JdbcTemplate backfillDb;
	static KafkaProducer<String, String> producer;
	static int postPort;
	static String zeebeRest;

	static final HttpClient http = HttpClient.newHttpClient();
	static final JsonMapper json = JsonMapper.builder().build();
	static final EventCodec codec = new EventCodec(json);

	@BeforeAll
	static void startEverything() throws Exception {
		Path initScript = Path.of("..", "..", "docker", "initdb", "01-create-service-databases.sql").toAbsolutePath()
				.normalize();
		assertThat(initScript).exists();
		postgres = new PostgreSQLContainer("postgres:16-alpine").withCopyFileToContainer(
				MountableFile.forHostPath(initScript), "/docker-entrypoint-initdb.d/01-create-service-databases.sql");
		kafka = new KafkaContainer("apache/kafka:4.1.2");
		camunda = CamundaTestContainer.create();
		postgres.start();
		kafka.start();
		camunda.start();
		zeebeRest = "http://" + camunda.getHost() + ":" + camunda.getMappedPort(8080);

		try (AdminClient admin = AdminClient.create(Map.of("bootstrap.servers", kafka.getBootstrapServers()))) {
			admin.createTopics(List.of(new NewTopic(TOPIC, 1, (short) 1))).all().get();
		}
		producer = new KafkaProducer<>(Map.of(
				ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, kafka.getBootstrapServers(),
				ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class,
				ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class));

		postApp = startApplication(PostServiceApplication.class, "post-service", "postdb",
				context -> ((GenericApplicationContext) context).registerBean(BackfillFaultFilter.class));
		postPort = port(postApp);
		feedApp = startApplication(FeedServiceApplication.class, "feed-service", "feeddb", null,
				"--clients.post-service-url=http://localhost:" + postPort, "--feed.ranking.sync-initial-delay=PT24H",
				"--feed.ranking.train-initial-delay=PT24H");

		orchestratorApp = startApplication(WorkflowOrchestratorApplication.class, "workflow-orchestrator",
				"backfilldb",
				context -> ((GenericApplicationContext) context).registerBean(ListenerProbe.class),
				"--backfill.post-service-url=http://localhost:" + postPort,
				"--backfill.feed-service-url=http://localhost:" + port(feedApp),
				"--backfill.interaction-service-url=http://localhost:1",
				"--backfill.comment-service-url=http://localhost:1",
				"--backfill.friend-service-url=http://localhost:1",
				"--backfill.retry-backoff=PT0.2S",
				"--camunda.client.grpc-address=http://" + camunda.getHost() + ":" + camunda.getMappedPort(26500),
				"--camunda.client.rest-address=" + zeebeRest);

		postDb = jdbc("postdb");
		feedDb = jdbc("feeddb");
		backfillDb = jdbc("backfilldb");

		await().atMost(TIMEOUT).untilAsserted(() -> assertThat(zeebe("/v2/process-definitions/search",
				"{\"filter\":{\"processDefinitionId\":\"" + PROCESS_ID + "\"}}").path("items")).isNotEmpty());
	}

	@AfterAll
	static void stop() {
		for (ConfigurableApplicationContext app : new ConfigurableApplicationContext[] { orchestratorApp, feedApp,
				postApp }) {
			if (app != null) {
				app.close();
			}
		}
		if (producer != null) {
			producer.close();
		}
		for (Startable container : new Startable[] { camunda, kafka, postgres }) {
			if (container != null) {
				container.stop();
			}
		}
	}

	@Test
	@Order(5)
	void t5_happyPath_backfilledEntriesCarryTheWorkflowKeyAndTheInstanceCompletes() throws Exception {
		UUID userId = UUID.randomUUID();
		UUID friendId = UUID.randomUUID();
		for (int i = 0; i < 3; i++) {
			insertPost(friendId, Instant.now().minusSeconds(60L * (i + 1)));
		}

		send(userId, friendshipCreated(UUID.randomUUID(), userId, friendId));

		JsonNode instance = awaitInstance(userId, "COMPLETED");
		String workflowKey = instance.path("processInstanceKey").asString();
		assertThat(feedDb.queryForList("""
				select j.workflow_key from feed_entry e join feed_backfill_job j on j.id = e.backfill_job_id
				where e.user_id = ?""", Long.class, userId)).hasSize(3).containsOnly(Long.parseLong(workflowKey));
		assertThat(feedDb.queryForObject("select status from feed_backfill_job where workflow_key = ?", String.class,
				Long.parseLong(workflowKey))).isEqualTo("COMPLETED");
		assertThat(feedDb.queryForList("select score from feed_entry where user_id = ?", Double.class, userId))
				.allSatisfy(score -> assertThat(score).as("no signals: score is 0.2 x recency").isBetween(0.19, 0.2));
		Map<String, JsonNode> variables = variablesOf(workflowKey);
		assertThat(variables.get("inserted").asInt()).isEqualTo(3);
		assertThat(variables.get("skipped").asInt()).isZero();
	}

	@Test
	@Order(6)
	void t6_businessErrorCompensatesOnlyWhatTheWorkflowCreated_fanOutRowSurvives() throws Exception {
		UUID userId = UUID.randomUUID();
		UUID friendId = UUID.randomUUID();
		feedDb.update("insert into follower (follower_id, followee_id) values (?, ?)", userId, friendId);

		UUID oldPost1 = insertPost(friendId, Instant.now().minusSeconds(86_400));
		UUID oldPost2 = insertPost(friendId, Instant.now().minusSeconds(86_400 * 2));

		UUID newPost = createPost(friendId, "fresh post that gets fanned out");
		await().atMost(TIMEOUT).untilAsserted(() -> assertThat(feedDb.queryForObject(
				"select count(*) from feed_entry where user_id = ? and post_id = ? and backfill_job_id is null",
				Long.class, userId, newPost)).isEqualTo(1L));

		feedDb.update("insert into blocked_pair (blocker_id, blocked_id) values (?, ?)", userId, friendId);

		send(userId, friendshipCreated(UUID.randomUUID(), userId, friendId));

		JsonNode instance = awaitInstance(userId, "COMPLETED");
		String workflowKey = instance.path("processInstanceKey").asString();

		assertThat(feedDb.queryForObject("select status from feed_backfill_job where workflow_key = ?", String.class,
				Long.parseLong(workflowKey))).isEqualTo("COMPENSATED");
		assertThat(feedDb.queryForObject("""
				select count(*) from feed_entry e join feed_backfill_job j on j.id = e.backfill_job_id
				where j.workflow_key = ?""", Long.class, Long.parseLong(workflowKey)))
				.as("(d) rows created by this workflow are gone").isZero();
		assertThat(feedDb.queryForList("select post_id from feed_entry where user_id = ?", UUID.class, userId))
				.as("(d) the two old posts the workflow inserted are gone")
				.doesNotContainAnyElementsOf(List.of(oldPost1, oldPost2));
		assertThat(feedDb.queryForList("select post_id from feed_entry where user_id = ?", UUID.class, userId))
				.as("(e) the fan-out row from step (a) must survive the compensation").containsExactly(newPost);
		assertThat(feedDb.queryForObject("select backfill_job_id from feed_entry where user_id = ?", UUID.class,
				userId)).as("(e) the surviving row is still not owned by any workflow").isNull();

		Map<String, JsonNode> variables = variablesOf(workflowKey);
		assertThat(variables.get("inserted").asInt()).as("rows the workflow really created").isEqualTo(2);
		assertThat(variables.get("skipped").asInt()).as("rows skipped by the primary key collision").isEqualTo(1);
		assertThat(variables.get("deleted").asInt()).as("rows the compensation deleted").isEqualTo(2);
		assertThat(elementsOf(workflowKey)).containsEntry("delete-feed-entries", "COMPLETED")
				.containsEntry("backfill-compensated", "COMPLETED").doesNotContainKey("backfilled");
	}

	@Test
	@Order(7)
	void t7_redeliveredFriendshipCreatedStartsExactlyOneWorkflow() throws Exception {
		UUID userId = UUID.randomUUID();
		UUID friendId = UUID.randomUUID();
		insertPost(friendId, Instant.now().minusSeconds(30));
		UUID eventId = UUID.randomUUID();
		String message = friendshipCreated(eventId, userId, friendId);

		send(userId, message);
		awaitInstance(userId, "COMPLETED");
		double attemptsBefore = startAttempts();
		int failuresBefore = ListenerProbe.failures.get();

		send(userId, message);

		UUID barrierEventId = UUID.randomUUID();
		UUID barrierUser = UUID.randomUUID();
		send(barrierUser, friendshipCreated(barrierEventId, barrierUser, UUID.randomUUID()));
		await().atMost(TIMEOUT).untilAsserted(() -> assertThat(backfillDb.queryForObject(
				"select count(*) from consumed_event where event_id = ?", Long.class, barrierEventId)).isEqualTo(1L));

		assertThat(zeebe("/v2/process-instances/search", instanceFilter(userId)).path("items")).hasSize(1);
		assertThat(ListenerProbe.failures.get() - failuresBefore).as("no listener error").isZero();
		assertThat(ListenerProbe.succeeded.stream().filter(message::equals).count()).isEqualTo(2L);
		assertThat(startAttempts() - attemptsBefore).as("start attempts after the duplicate (the barrier only)")
				.isEqualTo(1.0);
		assertThat(backfillDb.queryForObject("select count(*) from consumed_event where event_id = ?", Long.class,
				eventId)).isEqualTo(1L);
	}

	@Test
	@Order(8)
	void t8_permanentFailureRaisesAnIncidentWithoutCompensation() throws Exception {
		UUID userId = UUID.randomUUID();
		UUID friendId = UUID.randomUUID();
		BackfillFaultFilter.arm(400, Integer.MAX_VALUE);
		try {
			send(userId, friendshipCreated(UUID.randomUUID(), userId, friendId));

			JsonNode instance = awaitInstance(userId, "ACTIVE");
			String workflowKey = instance.path("processInstanceKey").asString();
			await().atMost(TIMEOUT).untilAsserted(() -> assertThat(zeebe("/v2/incidents/search",
					"{\"filter\":{\"processInstanceKey\":\"" + workflowKey + "\"}}").path("items")).isNotEmpty());
			JsonNode incident = zeebe("/v2/incidents/search",
					"{\"filter\":{\"processInstanceKey\":\"" + workflowKey + "\"}}").path("items").get(0);
			assertThat(incident.path("errorType").asString()).isEqualTo("JOB_NO_RETRIES");
			assertThat(incident.path("elementId").asString()).isEqualTo("fetch-candidate-posts");

			JsonNode after = zeebe("/v2/process-instances/search", instanceFilter(userId)).path("items").get(0);
			assertThat(after.path("state").asString()).isEqualTo("ACTIVE");
			assertThat(after.path("hasIncident").asBoolean()).isTrue();
			assertThat(elementsOf(workflowKey)).doesNotContainKeys("delete-feed-entries", "backfill-compensated",
					"backfilled");
			assertThat(feedDb.queryForObject("select count(*) from feed_entry where user_id = ?", Long.class, userId))
					.isZero();
			assertThat(BackfillFaultFilter.requests.get()).isEqualTo(1);

			zeebe("/v2/process-instances/" + workflowKey + "/cancellation", "{}");
		}
		finally {
			BackfillFaultFilter.disarm();
		}
	}

	@Test
	@Order(9)
	void t9_transientFailureIsRetriedByZeebeAndByNothingElse() throws Exception {
		UUID userId = UUID.randomUUID();
		UUID friendId = UUID.randomUUID();
		insertPost(friendId, Instant.now().minusSeconds(30));
		BackfillFaultFilter.arm(503, 2);
		try {
			send(userId, friendshipCreated(UUID.randomUUID(), userId, friendId));

			awaitInstance(userId, "COMPLETED");
			assertThat(BackfillFaultFilter.requests.get()).as("two failures, then one call per direction").isEqualTo(4);
			assertThat(feedDb.queryForObject("select count(*) from feed_entry where user_id = ?", Long.class, userId))
					.isEqualTo(1L);
		}
		finally {
			BackfillFaultFilter.disarm();
		}
	}

	@Test
	@Order(10)
	void t10_zeebeMessageIdCoversTheGapTheInboxCannot() throws Exception {
		UUID userId = UUID.randomUUID();
		UUID friendId = UUID.randomUUID();
		insertPost(friendId, Instant.now().minusSeconds(30));
		UUID eventId = UUID.randomUUID();
		String message = friendshipCreated(eventId, userId, friendId);
		send(userId, message);
		awaitInstance(userId, "COMPLETED");

		backfillDb.update("delete from consumed_event where event_id = ?", eventId);
		double attemptsBefore = startAttempts();
		int failuresBefore = ListenerProbe.failures.get();

		send(userId, message);
		UUID barrierEventId = UUID.randomUUID();
		UUID barrierUser = UUID.randomUUID();
		send(barrierUser, friendshipCreated(barrierEventId, barrierUser, UUID.randomUUID()));
		await().atMost(TIMEOUT).untilAsserted(() -> assertThat(backfillDb.queryForObject(
				"select count(*) from consumed_event where event_id = ?", Long.class, barrierEventId)).isEqualTo(1L));

		assertThat(startAttempts() - attemptsBefore).isEqualTo(2.0);
		assertThat(ListenerProbe.failures.get() - failuresBefore).as("no listener error").isZero();
		assertThat(zeebe("/v2/process-instances/search", instanceFilter(userId)).path("items")).hasSize(1);
	}

	public static class BackfillFaultFilter extends OncePerRequestFilter {

		static final AtomicInteger requests = new AtomicInteger();
		private static volatile int status;
		private static final AtomicInteger failuresLeft = new AtomicInteger();

		static void arm(int failureStatus, int times) {
			requests.set(0);
			status = failureStatus;
			failuresLeft.set(times);
		}

		static void disarm() {
			failuresLeft.set(0);
		}

		@Override
		protected boolean shouldNotFilter(HttpServletRequest request) {
			return !"/internal/posts/backfill/candidates".equals(request.getRequestURI());
		}

		@Override
		protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
				throws ServletException, IOException {
			requests.incrementAndGet();
			if (failuresLeft.getAndUpdate(left -> left > 0 ? left - 1 : 0) > 0) {
				response.setStatus(status);
				response.setHeader("Retry-After", "1");
				return;
			}
			chain.doFilter(request, response);
		}
	}

	public static class ListenerProbe implements RecordInterceptor<Object, Object> {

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
				"--eureka.client.enabled=false",
				"--server.port=0",
				"--spring.datasource.url=jdbc:postgresql://" + postgres.getHost() + ":" + postgres.getMappedPort(5432)
						+ "/" + database,
				"--spring.datasource.username=" + postgres.getUsername(),
				"--spring.datasource.password=" + postgres.getPassword(),
				"--spring.kafka.bootstrap-servers=" + kafka.getBootstrapServers(),
				"--logging.level.root=WARN",
				"--logging.level.com.hwymin=INFO"));
		if (!module.equals("workflow-orchestrator")) {
			arguments.add("--camunda.client.enabled=false");
		}
		arguments.addAll(List.of(extraArguments));

		SpringApplicationBuilder builder = new SpringApplicationBuilder(application).web(WebApplicationType.SERVLET);
		if (initializer != null) {
			builder.initializers(initializer);
		}
		return builder.run(arguments.toArray(String[]::new));
	}

	static int port(ConfigurableApplicationContext app) {
		return Integer.parseInt(app.getEnvironment().getProperty("local.server.port"));
	}

	static JdbcTemplate jdbc(String database) {
		return new JdbcTemplate(new DriverManagerDataSource(
				"jdbc:postgresql://" + postgres.getHost() + ":" + postgres.getMappedPort(5432) + "/" + database,
				postgres.getUsername(), postgres.getPassword()));
	}

	static UUID insertPost(UUID authorId, Instant createdAt) {
		UUID id = UUID.randomUUID();
		postDb.update("insert into post (id, author_id, content, created_at) values (?, ?, ?, ?)", id, authorId,
				"seeded post", Timestamp.from(createdAt));
		return id;
	}

	static UUID createPost(UUID authorId, String content) {
		return postApp.getBean(CreatePostUseCase.class).create(authorId, content, "PUBLIC", List.of()).post().getId();
	}

	static String friendshipCreated(UUID eventId, UUID userId, UUID friendId) {
		JsonNode payload = json.valueToTree(Map.of("userId", userId.toString(), "friendId", friendId.toString()));
		return codec.toJson(new EventEnvelope(eventId, TOPIC, userId + ":" + friendId, Instant.now(), payload));
	}

	static void send(UUID key, String message) throws Exception {
		producer.send(new ProducerRecord<>(TOPIC, key.toString(), message)).get();
	}

	static double startAttempts() {
		return orchestratorApp.getBean(MeterRegistry.class).get("backfill.workflow.start.attempts").counter().count();
	}

	static JsonNode zeebe(String path, String body) throws Exception {
		HttpResponse<String> response = http.send(HttpRequest.newBuilder(URI.create(zeebeRest + path))
				.header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(body)).build(),
				HttpResponse.BodyHandlers.ofString());
		assertThat(response.statusCode()).as(path + " -> " + response.body()).isBetween(200, 204);
		return response.body().isBlank() ? json.createObjectNode() : json.readTree(response.body());
	}

	static String instanceFilter(UUID userId) {
		return json.writeValueAsString(Map.of("filter", Map.of("processDefinitionId", PROCESS_ID, "variables",
				List.of(Map.of("name", "userId", "value", json.writeValueAsString(userId.toString()))))));
	}

	static JsonNode awaitInstance(UUID userId, String state) {
		JsonNode[] found = new JsonNode[1];
		await().atMost(TIMEOUT).pollInterval(Duration.ofMillis(300)).untilAsserted(() -> {
			JsonNode items = zeebe("/v2/process-instances/search", instanceFilter(userId)).path("items");
			assertThat(items).as("process instance of user " + userId).isNotEmpty();
			assertThat(items.get(0).path("state").asString()).isEqualTo(state);
			found[0] = items.get(0);
		});
		return found[0];
	}

	static Map<String, JsonNode> variablesOf(String processInstanceKey) throws Exception {
		Map<String, JsonNode> variables = new HashMap<>();
		for (JsonNode item : zeebe("/v2/variables/search",
				"{\"filter\":{\"processInstanceKey\":\"" + processInstanceKey + "\"},\"page\":{\"limit\":100}}")
				.path("items")) {
			variables.put(item.path("name").asString(), json.readTree(item.path("value").asString()));
		}
		return variables;
	}

	static Map<String, String> elementsOf(String processInstanceKey) throws Exception {
		Map<String, String> elements = new HashMap<>();
		for (JsonNode item : zeebe("/v2/element-instances/search",
				"{\"filter\":{\"processInstanceKey\":\"" + processInstanceKey + "\"},\"page\":{\"limit\":100}}")
				.path("items")) {
			elements.put(item.path("elementId").asString(), item.path("state").asString());
		}
		return elements;
	}
}
