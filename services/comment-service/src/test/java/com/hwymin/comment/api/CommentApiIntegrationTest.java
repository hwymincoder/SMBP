package com.hwymin.comment.api;

import com.hwymin.messaging.outbox.OutboxPublisher;
import com.nimbusds.jose.JOSEObjectType;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Chạy service thật (HTTP, Spring Security, JPA, Flyway) trên Postgres thật trong container. Access token được ký bằng
 * khoá RSA của test, phát qua một JWKS server nhỏ giống endpoint /.well-known/jwks.json của user-service, nên đi đúng
 * đường kiểm token thật (tải JWKS, khớp kid, kiểm issuer/hạn). OutboxPublisher bị thay bằng mock: test không cần Kafka,
 * và kiểm event bằng cách đọc thẳng bảng outbox_event.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class CommentApiIntegrationTest {

	static final String ISSUER = "smbp-user-service";
	static final String IMAGE_URL = "https://cdn.example.com/a.png";

	static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:16-alpine").withDatabaseName("commentdb");
	static final RSAKey SIGNING_KEY;
	static final HttpServer JWKS_SERVER;

	static {
		try {
			POSTGRES.start();
			SIGNING_KEY = new RSAKeyGenerator(2048).keyID("test-key").generate();
			byte[] jwks = new JWKSet(SIGNING_KEY.toPublicJWK()).toString().getBytes(StandardCharsets.UTF_8);
			JWKS_SERVER = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
			JWKS_SERVER.createContext("/.well-known/jwks.json", exchange -> {
				exchange.getResponseHeaders().add("Content-Type", "application/json");
				exchange.sendResponseHeaders(200, jwks.length);
				exchange.getResponseBody().write(jwks);
				exchange.close();
			});
			JWKS_SERVER.start();
		}
		catch (Exception ex) {
			throw new IllegalStateException(ex);
		}
	}

	@DynamicPropertySource
	static void properties(DynamicPropertyRegistry registry) {
		registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
		registry.add("spring.datasource.username", POSTGRES::getUsername);
		registry.add("spring.datasource.password", POSTGRES::getPassword);
		registry.add("spring.security.oauth2.resourceserver.jwt.jwk-set-uri",
				() -> "http://localhost:" + JWKS_SERVER.getAddress().getPort() + "/.well-known/jwks.json");
		registry.add("eureka.client.enabled", () -> "false");
		registry.add("spring.kafka.listener.auto-startup", () -> "false");
		registry.add("spring.cloud.config.enabled", () -> "false");
	}

	static final JsonMapper JSON = JsonMapper.builder().build();
	static final HttpClient HTTP = HttpClient.newHttpClient();

	@MockitoBean
	OutboxPublisher outboxPublisher;

	@MockitoBean
	com.hwymin.comment.domain.port.PostLookup postLookup;

	@org.junit.jupiter.api.BeforeEach
	void postExists() {
		org.mockito.Mockito.when(postLookup.find(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any()))
				.thenReturn(java.util.Optional.of(new com.hwymin.comment.domain.port.PostLookup.PostInfo(alice, true)));
	}

	@Autowired
	JdbcTemplate jdbc;

	@Value("${local.server.port}")
	int port;

	final UUID alice = UUID.randomUUID();
	final UUID bob = UUID.randomUUID();
	final UUID postId = UUID.randomUUID();

	// ---------------------------------------------------------------- auth

	@Test
	void requestsWithoutAValidTokenAreRejected() throws Exception {
		String path = "/api/v1/posts/" + postId + "/comments";
		Response missing = call("GET", path, null, null);
		assertThat(missing.status).isEqualTo(401);
		assertThat(missing.body.path("code").asString()).isEqualTo("UNAUTHORIZED");

		assertThat(call("GET", path, sign(SIGNING_KEY, "someone-else", alice, Instant.now().plusSeconds(300)), null).status)
				.as("wrong issuer").isEqualTo(401);
		assertThat(call("GET", path, sign(SIGNING_KEY, ISSUER, alice, Instant.now().minusSeconds(600)), null).status)
				.as("expired").isEqualTo(401);
		RSAKey otherKey = new RSAKeyGenerator(2048).keyID("test-key").generate();
		assertThat(call("GET", path, sign(otherKey, ISSUER, alice, Instant.now().plusSeconds(300)), null).status)
				.as("signed by a key that is not in the JWKS").isEqualTo(401);
		assertThat(call("GET", path, token(alice), null).status).isEqualTo(200);
	}

	@Test
	void healthIsPublic() throws Exception {
		assertThat(call("GET", "/actuator/health", null, null).status).isEqualTo(200);
	}

	// ---------------------------------------------------------------- C-01

	@Test
	void c01_commentWithImageAndMentions() throws Exception {
		Response created = call("POST", "/api/v1/posts/" + postId + "/comments", token(alice), Map.of(
				"content", "  hello @bob  ",
				"mentionedUserIds", List.of(bob, bob),
				"media", List.of(Map.of("mediaId", UUID.randomUUID(), "url", IMAGE_URL, "width", 640, "height", 480))));

		assertThat(created.status).isEqualTo(201);
		JsonNode c = created.body;
		assertThat(c.path("postId").asString()).isEqualTo(postId.toString());
		assertThat(c.path("authorId").asString()).as("author comes from the token").isEqualTo(alice.toString());
		assertThat(c.path("parentId").isNull()).isTrue();
		assertThat(c.path("content").asString()).isEqualTo("hello @bob");
		assertThat(c.path("mentionedUserIds")).hasSize(1);
		assertThat(c.path("mentionedUserIds").get(0).asString()).isEqualTo(bob.toString());
		assertThat(c.path("media")).hasSize(1);
		assertThat(c.path("media").get(0).path("mediaType").asString()).isEqualTo("IMAGE");
		assertThat(c.path("media").get(0).path("width").asInt()).isEqualTo(640);
		assertThat(c.path("replyCount").asInt()).isZero();
		assertThat(c.path("edited").asBoolean()).isFalse();

		// Đúng một dòng outbox, cùng transaction với bình luận.
		Map<String, Object> event = jdbc.queryForMap(
				"SELECT event_type, partition_key, payload::text AS payload FROM outbox_event WHERE aggregate_id = ?",
				c.path("id").asString());
		assertThat(event.get("event_type")).isEqualTo("comment.comment.created.v1");
		assertThat(event.get("partition_key")).isEqualTo(postId.toString());
		JsonNode payload = JSON.readTree((String) event.get("payload"));
		assertThat(payload.path("authorId").asString()).isEqualTo(alice.toString());
		assertThat(payload.path("mentionedUserIds").get(0).asString()).isEqualTo(bob.toString());

		assertThat(count(postId)).isEqualTo(1);
	}

	@Test
	void c01_imageOnlyCommentIsAllowed() throws Exception {
		Response created = call("POST", "/api/v1/posts/" + postId + "/comments", token(alice),
				Map.of("media", List.of(Map.of("mediaId", UUID.randomUUID(), "url", IMAGE_URL))));
		assertThat(created.status).isEqualTo(201);
		assertThat(created.body.path("content").asString()).isEmpty();
	}

	@Test
	void c01_imageServedFromTheSameSiteIsAllowed() throws Exception {
		// Trên EC2 MINIO_PUBLIC_URL=/media nên URL ảnh là đường dẫn tương đối; trước bản sửa bình luận/trả lời bị 400
		String imagePath = "/media/smbp-media/images/" + UUID.randomUUID() + ".png";
		Response created = call("POST", "/api/v1/posts/" + postId + "/comments", token(alice),
				Map.of("media", List.of(Map.of("mediaId", UUID.randomUUID(), "url", imagePath))));
		assertThat(created.status).isEqualTo(201);
		assertThat(created.body.path("media").get(0).path("url").asString()).isEqualTo(imagePath);

		Response reply = call("POST", "/api/v1/comments/" + created.body.path("id").asString() + "/replies", token(alice),
				Map.of("media", List.of(Map.of("mediaId", UUID.randomUUID(), "url", imagePath))));
		assertThat(reply.status).isEqualTo(201);
		assertThat(reply.body.path("media").get(0).path("url").asString()).isEqualTo(imagePath);
	}

	@Test
	void c01_invalidInputIsRejected() throws Exception {
		String path = "/api/v1/posts/" + postId + "/comments";
		assertInvalid(call("POST", path, token(alice), Map.of("content", "   ")), "INVALID_REQUEST");
		assertInvalid(call("POST", path, token(alice), Map.of("content", "x".repeat(2001))), "INVALID_REQUEST");
		assertInvalid(call("POST", path, token(alice), Map.of("content", "hi",
				"media", List.of(Map.of("mediaId", UUID.randomUUID(), "url", IMAGE_URL, "mediaType", "VIDEO")))),
				"INVALID_REQUEST");
		assertInvalid(call("POST", path, token(alice), Map.of(
				"media", List.of(Map.of("mediaId", UUID.randomUUID(), "url", "//evil.example.com/a.png")))),
				"INVALID_REQUEST");
		assertInvalid(call("POST", "/api/v1/posts/not-a-uuid/comments", token(alice), Map.of("content", "hi")),
				"INVALID_REQUEST");
		assertInvalid(callRaw("POST", path, token(alice), "{not json"), "MALFORMED_JSON");
		assertThat(count(postId)).isZero();
	}

	// ---------------------------------------------------------------- C-02

	@Test
	void c02_replyToRootComment() throws Exception {
		String rootId = comment(alice, postId, "root");
		Response reply = call("POST", "/api/v1/comments/" + rootId + "/replies", token(bob), Map.of("content", "a reply"));

		assertThat(reply.status).isEqualTo(201);
		assertThat(reply.body.path("parentId").asString()).isEqualTo(rootId);
		assertThat(reply.body.path("postId").asString()).as("reply belongs to the parent's post")
				.isEqualTo(postId.toString());
		assertThat(rootsOf(postId).getFirst().path("replyCount").asInt()).isEqualTo(1);
		assertThat(count(postId)).as("replies count too").isEqualTo(2);

		String payload = jdbc.queryForObject("SELECT payload::text FROM outbox_event WHERE aggregate_id = ?",
				String.class, reply.body.path("id").asString());
		assertThat(JSON.readTree(payload).path("parentAuthorId").asString()).isEqualTo(alice.toString());
	}

	@Test
	void c02_replyIsOneLevelOnly() throws Exception {
		String rootId = comment(alice, postId, "root");
		String replyId = reply(bob, rootId, "reply");
		Response nested = call("POST", "/api/v1/comments/" + replyId + "/replies", token(alice), Map.of("content", "x"));
		assertThat(nested.status).isEqualTo(400);
		assertThat(nested.body.path("code").asString()).isEqualTo("REPLY_DEPTH_EXCEEDED");
	}

	@Test
	void c02_replyToMissingOrDeletedCommentIs404() throws Exception {
		Response missing = call("POST", "/api/v1/comments/" + UUID.randomUUID() + "/replies", token(bob),
				Map.of("content", "x"));
		assertThat(missing.status).isEqualTo(404);
		assertThat(missing.body.path("code").asString()).isEqualTo("COMMENT_NOT_FOUND");

		String rootId = comment(alice, postId, "root");
		assertThat(call("DELETE", "/api/v1/comments/" + rootId, token(alice), null).status).isEqualTo(204);
		assertThat(call("POST", "/api/v1/comments/" + rootId + "/replies", token(bob), Map.of("content", "x")).status)
				.isEqualTo(404);
	}

	// ---------------------------------------------------------------- C-03

	@Test
	void c03_rootCommentsOldestFirstWithCursor() throws Exception {
		List<String> created = new ArrayList<>();
		for (int i = 1; i <= 5; i++) {
			created.add(comment(alice, postId, "c" + i));
		}
		reply(bob, created.getFirst(), "reply is not a root comment");
		comment(alice, UUID.randomUUID(), "other post");

		List<String> seen = new ArrayList<>();
		String cursor = null;
		int pages = 0;
		do {
			String path = "/api/v1/posts/" + postId + "/comments?limit=2" + (cursor == null ? "" : "&cursor=" + cursor);
			Response page = call("GET", path, token(bob), null);
			assertThat(page.status).isEqualTo(200);
			page.body.path("items").forEach(item -> seen.add(item.path("id").asString()));
			cursor = page.body.path("nextCursor").isNull() ? null : page.body.path("nextCursor").asString();
			pages++;
		}
		while (cursor != null);

		assertThat(pages).isEqualTo(3);
		assertThat(seen).as("every root exactly once, oldest first").containsExactlyElementsOf(created);
	}

	@Test
	void c03_badPagingParametersAreRejected() throws Exception {
		String path = "/api/v1/posts/" + postId + "/comments";
		assertInvalid(call("GET", path + "?cursor=garbage", token(alice), null), "INVALID_CURSOR");
		assertInvalid(call("GET", path + "?limit=0", token(alice), null), "INVALID_REQUEST");
		assertInvalid(call("GET", path + "?limit=51", token(alice), null), "INVALID_REQUEST");
	}

	// ---------------------------------------------------------------- C-04

	@Test
	void c04_repliesOldestFirstWithCursor() throws Exception {
		String rootId = comment(alice, postId, "root");
		List<String> replies = List.of(reply(bob, rootId, "r1"), reply(alice, rootId, "r2"), reply(bob, rootId, "r3"));

		Response first = call("GET", "/api/v1/comments/" + rootId + "/replies?limit=2", token(alice), null);
		assertThat(first.status).isEqualTo(200);
		assertThat(ids(first.body)).containsExactly(replies.get(0), replies.get(1));

		Response second = call("GET", "/api/v1/comments/" + rootId + "/replies?limit=2&cursor="
				+ first.body.path("nextCursor").asString(), token(alice), null);
		assertThat(ids(second.body)).containsExactly(replies.get(2));
		assertThat(second.body.path("nextCursor").isNull()).isTrue();

		assertThat(call("GET", "/api/v1/comments/" + UUID.randomUUID() + "/replies", token(alice), null).status)
				.isEqualTo(404);
	}

	// ---------------------------------------------------------------- C-05

	@Test
	void c05_onlyTheAuthorCanEdit() throws Exception {
		String id = comment(alice, postId, "original");

		Response forbidden = call("PUT", "/api/v1/comments/" + id, token(bob), Map.of("content", "hacked"));
		assertThat(forbidden.status).isEqualTo(403);
		assertThat(forbidden.body.path("code").asString()).isEqualTo("NOT_COMMENT_AUTHOR");

		Response edited = call("PUT", "/api/v1/comments/" + id, token(alice),
				Map.of("content", "  fixed typo ", "mentionedUserIds", List.of(bob)));
		assertThat(edited.status).isEqualTo(200);
		assertThat(edited.body.path("content").asString()).isEqualTo("fixed typo");
		assertThat(edited.body.path("edited").asBoolean()).isTrue();
		assertThat(edited.body.path("editedAt").isNull()).isFalse();
		assertThat(edited.body.path("mentionedUserIds").get(0).asString()).isEqualTo(bob.toString());
		assertThat(rootsOf(postId).getFirst().path("content").asString()).isEqualTo("fixed typo");

		assertInvalid(call("PUT", "/api/v1/comments/" + id, token(alice), Map.of("content", " ")), "INVALID_REQUEST");
		assertThat(call("PUT", "/api/v1/comments/" + UUID.randomUUID(), token(alice), Map.of("content", "x")).status)
				.isEqualTo(404);
	}

	// ---------------------------------------------------------------- C-06

	@Test
	void c06_softDeleteKeepsTheReplyThread() throws Exception {
		String rootId = comment(alice, postId, "root");
		String replyId = reply(bob, rootId, "reply");
		String lonelyId = comment(alice, postId, "no replies");
		assertThat(count(postId)).isEqualTo(3);

		assertThat(call("DELETE", "/api/v1/comments/" + rootId, token(bob), null).status).as("not the author")
				.isEqualTo(403);
		assertThat(call("DELETE", "/api/v1/comments/" + rootId, token(alice), null).status).isEqualTo(204);
		assertThat(call("DELETE", "/api/v1/comments/" + rootId, token(alice), null).status).as("idempotent")
				.isEqualTo(204);
		assertThat(call("DELETE", "/api/v1/comments/" + lonelyId, token(alice), null).status).isEqualTo(204);
		assertThat(count(postId)).as("decremented once per comment").isEqualTo(1);
		assertThat(jdbc.queryForObject("""
				SELECT count(*) FROM outbox_event WHERE aggregate_id = ? AND event_type = 'comment.comment.deleted.v1'
				AND partition_key = ?""", Integer.class, rootId, postId.toString()))
				.as("one deleted event per comment, none for the idempotent retry").isEqualTo(1);

		// Gốc đã xoá nhưng còn reply: hiện dạng placeholder, không lộ nội dung/tác giả. Gốc không có reply: ẩn hẳn.
		List<JsonNode> roots = rootsOf(postId);
		assertThat(roots).hasSize(1);
		JsonNode placeholder = roots.getFirst();
		assertThat(placeholder.path("id").asString()).isEqualTo(rootId);
		assertThat(placeholder.path("deleted").asBoolean()).isTrue();
		assertThat(placeholder.path("content").isNull()).isTrue();
		assertThat(placeholder.path("authorId").isNull()).isTrue();
		assertThat(ids(call("GET", "/api/v1/comments/" + rootId + "/replies", token(alice), null).body))
				.containsExactly(replyId);

		// Xoá reply cuối cùng: gốc đã xoá không còn gì để giữ nên biến mất khỏi danh sách.
		assertThat(call("DELETE", "/api/v1/comments/" + replyId, token(bob), null).status).isEqualTo(204);
		assertThat(rootsOf(postId)).isEmpty();
		assertThat(count(postId)).isZero();

		assertThat(jdbc.queryForObject("SELECT count(*) FROM comments WHERE post_id = ?", Integer.class, postId))
				.as("soft delete: rows are kept").isEqualTo(3);
		assertThat(call("PUT", "/api/v1/comments/" + rootId, token(alice), Map.of("content", "x")).status)
				.as("a deleted comment cannot be edited").isEqualTo(404);
	}

	// ---------------------------------------------------------------- C-07

	@Test
	void c07_countIsZeroForAPostWithoutComments() throws Exception {
		Response response = call("GET", "/api/v1/posts/" + postId + "/comments/count", token(alice), null);
		assertThat(response.status).isEqualTo(200);
		assertThat(response.body.path("postId").asString()).isEqualTo(postId.toString());
		assertThat(response.body.path("count").asInt()).isZero();
	}

	// ---------------------------------------------------------------- quyền xem bài viết

	/** Bob không xem được bài (bài FRIENDS/PRIVATE, hoặc hai bên chặn nhau): post-service trả viewable = false. */
	void bobCannotSeeThePost() {
		org.mockito.Mockito.when(postLookup.find(org.mockito.ArgumentMatchers.eq(postId), org.mockito.ArgumentMatchers.eq(bob)))
				.thenReturn(java.util.Optional.of(new com.hwymin.comment.domain.port.PostLookup.PostInfo(alice, false)));
	}

	@Test
	void commentsOfAPostTheViewerCannotSeeAreHidden() throws Exception {
		String rootId = comment(alice, postId, "only for friends");
		reply(alice, rootId, "still only for friends");
		bobCannotSeeThePost();

		Response list = call("GET", "/api/v1/posts/" + postId + "/comments", token(bob), null);
		assertThat(list.status).as("C-03").isEqualTo(404);
		assertThat(list.body.path("code").asString()).isEqualTo("POST_NOT_FOUND");

		Response count = call("GET", "/api/v1/posts/" + postId + "/comments/count", token(bob), null);
		assertThat(count.status).as("C-07").isEqualTo(404);
		assertThat(count.body.path("code").asString()).isEqualTo("POST_NOT_FOUND");

		Response replies = call("GET", "/api/v1/comments/" + rootId + "/replies", token(bob), null);
		assertThat(replies.status).as("C-04").isEqualTo(404);
		assertThat(replies.body.path("code").asString()).isEqualTo("COMMENT_NOT_FOUND");

		Response reply = call("POST", "/api/v1/comments/" + rootId + "/replies", token(bob), Map.of("content", "hi"));
		assertThat(reply.status).as("C-02").isEqualTo(404);
		assertThat(reply.body.path("code").asString()).isEqualTo("COMMENT_NOT_FOUND");
		assertThat(jdbc.queryForObject("SELECT reply_count FROM comments WHERE id = ?::uuid", Integer.class, rootId))
				.as("the refused reply is not counted").isEqualTo(1);

		Response locate = call("GET", "/api/v1/comments/" + rootId, token(bob), null);
		assertThat(locate.status).as("C-08").isEqualTo(404);
		assertThat(locate.body.path("code").asString()).isEqualTo("COMMENT_NOT_FOUND");

		Response create = call("POST", "/api/v1/posts/" + postId + "/comments", token(bob), Map.of("content", "hi"));
		assertThat(create.status).as("C-01").isEqualTo(404);
		assertThat(create.body.path("code").asString()).isEqualTo("POST_NOT_FOUND");

		assertThat(call("GET", "/api/v1/posts/" + postId + "/comments", token(alice), null).status)
				.as("someone who can see the post still reads its comments").isEqualTo(200);
		assertThat(call("GET", "/api/v1/comments/" + rootId + "/replies", token(alice), null).status).isEqualTo(200);
		Response located = call("GET", "/api/v1/comments/" + rootId, token(alice), null);
		assertThat(located.status).isEqualTo(200);
		assertThat(located.body.path("postId").asString()).isEqualTo(postId.toString());
		assertThat(count(postId)).isEqualTo(2);
	}

	@Test
	void commentsOfAMissingPostAre404() throws Exception {
		UUID gone = UUID.randomUUID();
		org.mockito.Mockito.when(postLookup.find(org.mockito.ArgumentMatchers.eq(gone), org.mockito.ArgumentMatchers.any()))
				.thenReturn(java.util.Optional.empty());

		assertThat(call("GET", "/api/v1/posts/" + gone + "/comments", token(alice), null).status).isEqualTo(404);
		assertThat(call("GET", "/api/v1/posts/" + gone + "/comments/count", token(alice), null).status).isEqualTo(404);
	}

	// ---------------------------------------------------------------- helpers

	record Response(int status, JsonNode body) {
	}

	String comment(UUID author, UUID post, String content) throws Exception {
		Response r = call("POST", "/api/v1/posts/" + post + "/comments", token(author), Map.of("content", content));
		assertThat(r.status).isEqualTo(201);
		return r.body.path("id").asString();
	}

	String reply(UUID author, String parentId, String content) throws Exception {
		Response r = call("POST", "/api/v1/comments/" + parentId + "/replies", token(author), Map.of("content", content));
		assertThat(r.status).isEqualTo(201);
		return r.body.path("id").asString();
	}

	List<JsonNode> rootsOf(UUID post) throws Exception {
		Response r = call("GET", "/api/v1/posts/" + post + "/comments?limit=50", token(alice), null);
		assertThat(r.status).isEqualTo(200);
		List<JsonNode> items = new ArrayList<>();
		r.body.path("items").forEach(items::add);
		return items;
	}

	int count(UUID post) throws Exception {
		return call("GET", "/api/v1/posts/" + post + "/comments/count", token(alice), null).body.path("count").asInt();
	}

	static List<String> ids(JsonNode page) {
		List<String> ids = new ArrayList<>();
		page.path("items").forEach(item -> ids.add(item.path("id").asString()));
		return ids;
	}

	static void assertInvalid(Response response, String code) {
		assertThat(response.status).isEqualTo(400);
		assertThat(response.body.path("code").asString()).isEqualTo(code);
	}

	Response call(String method, String path, String token, Object body) throws Exception {
		return callRaw(method, path, token, body == null ? null : JSON.writeValueAsString(body));
	}

	Response callRaw(String method, String path, String token, String body) throws Exception {
		HttpRequest.Builder request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
				.method(method, body == null ? HttpRequest.BodyPublishers.noBody()
						: HttpRequest.BodyPublishers.ofString(body));
		if (body != null) {
			request.header("Content-Type", "application/json");
		}
		if (token != null) {
			request.header("Authorization", "Bearer " + token);
		}
		HttpResponse<String> response = HTTP.send(request.build(), HttpResponse.BodyHandlers.ofString());
		JsonNode json = response.body().isEmpty() ? JSON.missingNode() : JSON.readTree(response.body());
		return new Response(response.statusCode(), json);
	}

	static String token(UUID user) throws Exception {
		return sign(SIGNING_KEY, ISSUER, user, Instant.now().plusSeconds(300));
	}

	static String sign(RSAKey key, String issuer, UUID subject, Instant expiresAt) throws Exception {
		JWTClaimsSet claims = new JWTClaimsSet.Builder().issuer(issuer).subject(subject.toString())
				.issueTime(Date.from(Instant.now().minusSeconds(900))).expirationTime(Date.from(expiresAt)).build();
		SignedJWT jwt = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(key.getKeyID())
				.type(JOSEObjectType.JWT).build(), claims);
		jwt.sign(new RSASSASigner(key));
		return jwt.serialize();
	}
}
