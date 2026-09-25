package com.hwymin.e2e;

import com.hwymin.orchestrator.WorkflowOrchestratorApplication;
import com.hwymin.feed.FeedServiceApplication;
import com.hwymin.messaging.event.EventCodec;
import com.hwymin.messaging.event.EventEnvelope;
import com.hwymin.post.PostServiceApplication;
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

/**
 * Workflow friend-backfill chạy thật: Kafka -> workflow-orchestrator -> Zeebe (container camunda/camunda dựng từ
 * compose.workflow.yml) -> worker -> post-service / feed-service. Dùng CHUNG một container Camunda cho mọi test vì nó
 * khởi động chậm; mỗi test dùng userId/friendId riêng nên không lẫn dữ liệu của nhau.
 */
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

		// Một partition: các test dựa vào thứ tự FIFO của topic (xem t7_...).
		try (AdminClient admin = AdminClient.create(Map.of("bootstrap.servers", kafka.getBootstrapServers()))) {
			admin.createTopics(List.of(new NewTopic(TOPIC, 1, (short) 1))).all().get();
		}
		producer = new KafkaProducer<>(Map.of(
				ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, kafka.getBootstrapServers(),
				ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class,
				ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class));

		postApp = startApplication(PostServiceApplication.class, "post-service", "postdb",
				// Ép post-service trả lỗi (t8, t9); xem BackfillFaultFilter.
				context -> ((GenericApplicationContext) context).registerBean(BackfillFaultFilter.class));
		feedApp = startApplication(FeedServiceApplication.class, "feed-service", "feeddb", null);
		postPort = port(postApp);

		orchestratorApp = startApplication(WorkflowOrchestratorApplication.class, "workflow-orchestrator",
				"backfilldb",
				// Boot tự gắn bean RecordInterceptor vào listener container: dùng để QUAN SÁT việc giao message (t7).
				context -> ((GenericApplicationContext) context).registerBean(ListenerProbe.class),
				"--backfill.post-service-url=http://localhost:" + postPort,
				"--backfill.feed-service-url=http://localhost:" + port(feedApp),
				"--backfill.retry-backoff=PT0.2S",
				"--camunda.client.grpc-address=http://" + camunda.getHost() + ":" + camunda.getMappedPort(26500),
				"--camunda.client.rest-address=" + zeebeRest);

		postDb = jdbc("postdb");
		feedDb = jdbc("feeddb");
		backfillDb = jdbc("backfilldb");

		// BPMN được deploy lúc orchestrator khởi động (@Deployment); chờ tới khi Zeebe thấy nó.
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

	// ------------------------------------------------------------------------------------------------ t5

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
		assertThat(feedDb.queryForList("select created_by_workflow_key from feed_entry where user_id = ?", Long.class,
				userId)).hasSize(3).containsOnly(Long.parseLong(workflowKey));
		Map<String, JsonNode> variables = variablesOf(workflowKey);
		assertThat(variables.get("inserted").asInt()).isEqualTo(3);
		assertThat(variables.get("skipped").asInt()).isZero();
	}

	// ------------------------------------------------------------------------------------------------ t6

	@Test
	@Order(6)
	void t6_businessErrorCompensatesOnlyWhatTheWorkflowCreated_fanOutRowSurvives() throws Exception {
		UUID userId = UUID.randomUUID();
		UUID friendId = UUID.randomUUID();
		// userId đang theo dõi friendId, nên post mới của friendId được fan-out (slice A) vào feed của userId.
		feedDb.update("insert into follower (follower_id, followee_id) values (?, ?)", userId, friendId);

		// Hai post CŨ của friendId, có từ trước khi theo dõi: ghi thẳng vào postdb, không qua outbox nên không được fan-out.
		UUID oldPost1 = insertPost(friendId, Instant.now().minusSeconds(86_400));
		UUID oldPost2 = insertPost(friendId, Instant.now().minusSeconds(86_400 * 2));

		// (a) Một post MỚI qua luồng slice A: fan-out ghi feed_entry (userId, newPost) với created_by_workflow_key = NULL.
		UUID newPost = createPost(friendId, "fresh post that gets fanned out");
		await().atMost(TIMEOUT).untilAsserted(() -> assertThat(feedDb.queryForObject(
				"select count(*) from feed_entry where user_id = ? and post_id = ? and created_by_workflow_key is null",
				Long.class, userId, newPost)).isEqualTo(1L));

		// (b) userId bị khoá: đây là điều kiện nghiệp vụ thật (bảng blocked_user), không phải cờ của test.
		feedDb.update("insert into blocked_user (user_id) values (?)", userId);

		// (c) Bắn FriendshipCreated: backfill lấy [newPost, oldPost1, oldPost2]. newPost đụng khoá chính (userId, newPost)
		// của dòng fan-out nên bị bỏ qua; hai post cũ được chèn với key của workflow. confirm-backfill thấy user bị khoá
		// nên compensation chạy.
		send(userId, friendshipCreated(UUID.randomUUID(), userId, friendId));

		JsonNode instance = awaitInstance(userId, "COMPLETED");
		String workflowKey = instance.path("processInstanceKey").asString();

		// (d) Mọi dòng mang key của workflow này đã bị xoá.
		assertThat(feedDb.queryForObject("select count(*) from feed_entry where created_by_workflow_key = ?",
				Long.class, Long.parseLong(workflowKey))).as("(d) rows created by this workflow are gone").isZero();
		assertThat(feedDb.queryForList("select post_id from feed_entry where user_id = ?", UUID.class, userId))
				.as("(d) the two old posts the workflow inserted are gone")
				.doesNotContainAnyElementsOf(List.of(oldPost1, oldPost2));
		// (e) QUAN TRỌNG NHẤT: dòng do fan-out ở bước (a) VẪN CÒN NGUYÊN, key vẫn là NULL. Compensation chỉ hoàn tác phần
		// workflow này tạo ra; nó không được đụng tới dữ liệu có từ trước. Kiểm tra trước các biến bên dưới để khi nó đỏ
		// thì đúng là assertion này báo, chứ không bị một kiểm tra khác che.
		assertThat(feedDb.queryForList("select post_id from feed_entry where user_id = ?", UUID.class, userId))
				.as("(e) the fan-out row from step (a) must survive the compensation").containsExactly(newPost);
		assertThat(feedDb.queryForObject("select created_by_workflow_key from feed_entry where user_id = ?", Long.class,
				userId)).as("(e) the surviving row is still not owned by any workflow").isNull();

		// Chứng minh test không rỗng: va chạm khoá chính có xảy ra, và compensation có thứ thật để xoá.
		Map<String, JsonNode> variables = variablesOf(workflowKey);
		assertThat(variables.get("inserted").asInt()).as("rows the workflow really created").isEqualTo(2);
		assertThat(variables.get("skipped").asInt()).as("rows skipped by the primary key collision").isEqualTo(1);
		assertThat(variables.get("deleted").asInt()).as("rows the compensation deleted").isEqualTo(2);
		assertThat(elementsOf(workflowKey)).containsEntry("delete-feed-entries", "COMPLETED")
				.containsEntry("backfill-compensated", "COMPLETED").doesNotContainKey("backfilled");
	}

	// ------------------------------------------------------------------------------------------------ t7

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

		// Bắn lại Y NGUYÊN message (cùng eventId), như khi Kafka giao lại.
		send(userId, message);

		// Không có gì thay đổi khi bản trùng bị bỏ qua nên không có gì để chờ. Dùng "mốc chặn": một event KHÁC gửi SAU bản
		// trùng. Topic một partition là FIFO, nên khi consumed_event của mốc xuất hiện thì bản trùng chắc chắn đã được xử
		// lý xong.
		UUID barrierEventId = UUID.randomUUID();
		UUID barrierUser = UUID.randomUUID();
		send(barrierUser, friendshipCreated(barrierEventId, barrierUser, UUID.randomUUID()));
		await().atMost(TIMEOUT).untilAsserted(() -> assertThat(backfillDb.queryForObject(
				"select count(*) from consumed_event where event_id = ?", Long.class, barrierEventId)).isEqualTo(1L));

		// Đúng MỘT process instance cho userId.
		assertThat(zeebe("/v2/process-instances/search", instanceFilter(userId)).path("items")).hasSize(1);
		// Bản trùng đã tới listener và được xử lý KHÔNG lỗi...
		assertThat(ListenerProbe.failures.get() - failuresBefore).as("no listener error").isZero();
		assertThat(ListenerProbe.succeeded.stream().filter(message::equals).count()).isEqualTo(2L);
		// ...nhưng InboxGuard đã chặn: chỉ mốc chặn được gọi sang Zeebe, bản trùng thì không. Nếu chỉ đếm process
		// instance thì phép kiểm tra này không phân biệt được InboxGuard với cơ chế chống trùng messageId của Zeebe.
		assertThat(startAttempts() - attemptsBefore).as("start attempts after the duplicate (the barrier only)")
				.isEqualTo(1.0);
		assertThat(backfillDb.queryForObject("select count(*) from consumed_event where event_id = ?", Long.class,
				eventId)).isEqualTo(1L);
	}

	// ------------------------------------------------------------------------------------------------ t8

	@Test
	@Order(8)
	void t8_permanentFailureRaisesAnIncidentWithoutCompensation() throws Exception {
		UUID userId = UUID.randomUUID();
		UUID friendId = UUID.randomUUID();
		BackfillFaultFilter.arm(400, Integer.MAX_VALUE);
		try {
			send(userId, friendshipCreated(UUID.randomUUID(), userId, friendId));

			// Chờ có incident (retries = 0 nên Zeebe tạo incident ngay).
			JsonNode instance = awaitInstance(userId, "ACTIVE");
			String workflowKey = instance.path("processInstanceKey").asString();
			await().atMost(TIMEOUT).untilAsserted(() -> assertThat(zeebe("/v2/incidents/search",
					"{\"filter\":{\"processInstanceKey\":\"" + workflowKey + "\"}}").path("items")).isNotEmpty());
			JsonNode incident = zeebe("/v2/incidents/search",
					"{\"filter\":{\"processInstanceKey\":\"" + workflowKey + "\"}}").path("items").get(0);
			assertThat(incident.path("errorType").asString()).isEqualTo("JOB_NO_RETRIES");
			assertThat(incident.path("elementId").asString()).isEqualTo("fetch-backfill-posts");

			// Instance KHÔNG hoàn tất, và 400 KHÔNG phải lỗi nghiệp vụ nên không compensation nào chạy.
			JsonNode after = zeebe("/v2/process-instances/search", instanceFilter(userId)).path("items").get(0);
			assertThat(after.path("state").asString()).isEqualTo("ACTIVE");
			assertThat(after.path("hasIncident").asBoolean()).isTrue();
			assertThat(elementsOf(workflowKey)).doesNotContainKeys("delete-feed-entries", "backfill-compensated",
					"backfilled");
			assertThat(feedDb.queryForObject("select count(*) from feed_entry where user_id = ?", Long.class, userId))
					.isZero();
			// retries = 0: đúng MỘT lần gọi post-service. Không retry ở đâu cả (Zeebe không, HTTP client cũng không).
			assertThat(BackfillFaultFilter.requests.get()).isEqualTo(1);

			zeebe("/v2/process-instances/" + workflowKey + "/cancellation", "{}");
		}
		finally {
			BackfillFaultFilter.disarm();
		}
	}

	// ------------------------------------------------------------------------------------------------ t9

	@Test
	@Order(9)
	void t9_transientFailureIsRetriedByZeebeAndByNothingElse() throws Exception {
		UUID userId = UUID.randomUUID();
		UUID friendId = UUID.randomUUID();
		insertPost(friendId, Instant.now().minusSeconds(30));
		// Hai lần đầu 503 kèm Retry-After (loại phản hồi mà client HTTP mặc định sẽ tự thử lại), lần ba bình thường.
		BackfillFaultFilter.arm(503, 2);
		try {
			send(userId, friendshipCreated(UUID.randomUUID(), userId, friendId));

			awaitInstance(userId, "COMPLETED");
			// Job có retries = 3: hai lần lỗi + một lần thành công = đúng 3 lần gọi. Nếu client HTTP tự retry thì con số
			// này lớn hơn số lần Zeebe giao job.
			assertThat(BackfillFaultFilter.requests.get()).isEqualTo(3);
			assertThat(feedDb.queryForObject("select count(*) from feed_entry where user_id = ?", Long.class, userId))
					.isEqualTo(1L);
		}
		finally {
			BackfillFaultFilter.disarm();
		}
	}

	// ------------------------------------------------------------------------------------------------ t10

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

		// Khe hở mà InboxGuard không đóng được: Zeebe đã nhận message nhưng commit của consumed_event bị mất. Mô phỏng bằng
		// cách xoá dòng inbox, để lần giao lại được coi là "lần đầu" và đi tới Zeebe lần nữa.
		backfillDb.update("delete from consumed_event where event_id = ?", eventId);
		double attemptsBefore = startAttempts();
		int failuresBefore = ListenerProbe.failures.get();

		send(userId, message);
		UUID barrierEventId = UUID.randomUUID();
		UUID barrierUser = UUID.randomUUID();
		send(barrierUser, friendshipCreated(barrierEventId, barrierUser, UUID.randomUUID()));
		await().atMost(TIMEOUT).untilAsserted(() -> assertThat(backfillDb.queryForObject(
				"select count(*) from consumed_event where event_id = ?", Long.class, barrierEventId)).isEqualTo(1L));

		// Bản trùng ĐÃ tới Zeebe (đếm được ở start attempts: nó + mốc chặn)...
		assertThat(startAttempts() - attemptsBefore).isEqualTo(2.0);
		// ...nhưng Zeebe từ chối nó nhờ messageId, listener coi đó là "đã xong" chứ không phải lỗi, và vẫn chỉ có một instance.
		assertThat(ListenerProbe.failures.get() - failuresBefore).as("no listener error").isZero();
		assertThat(zeebe("/v2/process-instances/search", instanceFilter(userId)).path("items")).hasSize(1);
	}

	// ------------------------------------------------------------------------------------------------ test doubles

	/**
	 * Filter chỉ có trong test, gắn vào post-service: đếm số lần gọi endpoint backfill và ép lỗi có kiểm soát. Không phải
	 * cờ trong code chạy thật; production không có filter này.
	 */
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
			return !"/internal/posts/backfill".equals(request.getRequestURI());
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

	/** Ghi lại mỗi message listener của orchestrator xử lý xong, và mỗi lần nó ném lỗi. */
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

	// ------------------------------------------------------------------------------------------------ helpers

	static ConfigurableApplicationContext startApplication(Class<?> application, String module, String database,
			ApplicationContextInitializer<ConfigurableApplicationContext> initializer, String... extraArguments) {
		// Các service đều có application.yml ở gốc classpath; khi chung một classpath chỉ file đầu tiên thắng. Nên trỏ
		// thẳng tới file của từng service: test vẫn chạy bằng cấu hình thật của service, chỉ ghi đè hạ tầng.
		Path config = Path.of("..", module, "src", "main", "resources", "application.yml").toAbsolutePath()
				.normalize();
		assertThat(config).exists();

		List<String> arguments = new ArrayList<>(List.of(
				"--spring.config.location=" + config.toUri(),
				"--spring.cloud.config.enabled=false",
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
		if (!module.equals("workflow-orchestrator")) {
			// Chỉ orchestrator dùng Zeebe; classpath test có Camunda starter nên phải tắt ở hai service còn lại.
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

	/** Ghi thẳng vào postdb, bỏ qua post-service: dựng "lịch sử" mà không phát event (nên không có fan-out). */
	static UUID insertPost(UUID authorId, Instant createdAt) {
		UUID id = UUID.randomUUID();
		postDb.update("insert into post (id, author_id, content, created_at) values (?, ?, ?, ?)", id, authorId,
				"seeded post", Timestamp.from(createdAt));
		return id;
	}

	/** Tạo post qua API thật của post-service, tức là qua luồng slice A (outbox -> Kafka -> fan-out). */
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

	// ---- Zeebe REST API (search dữ liệu do Zeebe xuất sang H2, nên hơi trễ so với thời điểm xảy ra)

	static JsonNode zeebe(String path, String body) throws Exception {
		HttpResponse<String> response = http.send(HttpRequest.newBuilder(URI.create(zeebeRest + path))
				.header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(body)).build(),
				HttpResponse.BodyHandlers.ofString());
		assertThat(response.statusCode()).as(path + " -> " + response.body()).isBetween(200, 204);
		return response.body().isBlank() ? json.createObjectNode() : json.readTree(response.body());
	}

	static String instanceFilter(UUID userId) {
		// Giá trị biến trong Zeebe là JSON: chuỗi "abc" được lưu và lọc dưới dạng "\"abc\"".
		return json.writeValueAsString(Map.of("filter", Map.of("processDefinitionId", PROCESS_ID, "variables",
				List.of(Map.of("name", "userId", "value", json.writeValueAsString(userId.toString()))))));
	}

	/** Chờ process instance của userId (tìm theo biến userId) đạt trạng thái mong muốn, rồi trả về nó. */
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

	/** elementId -> trạng thái, của mọi element đã được kích hoạt trong process instance. */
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
