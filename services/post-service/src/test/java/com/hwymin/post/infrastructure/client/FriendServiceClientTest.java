package com.hwymin.post.infrastructure.client;

import com.hwymin.post.application.exception.ServiceException;
import com.hwymin.post.domain.port.RelationshipPort;
import com.hwymin.post.domain.port.RelationshipPort.Relationship;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * {@link FriendServiceClient} over OpenFeign against a fake friend-service, in direct-URL mode
 * ({@code clients.friend-service-url} set, as in application.yml).
 */
@SpringBootTest(classes = FriendFeignTestApplication.class)
class FriendServiceClientTest {

		private static final FriendServiceStub STUB = startStub();

		@DynamicPropertySource
		static void properties(DynamicPropertyRegistry registry) {
			for (String property : FriendFeignTestApplication.COMMON_PROPERTIES) {
				String[] kv = property.split("=", 2);
				registry.add(kv[0], () -> kv[1]);
			}
			registry.add("clients.friend-service-url", STUB::url);
		}

		@Autowired
		private RelationshipPort relationships;

		@BeforeEach
		void reset() {
			STUB.reset();
		}

		@AfterAll
		static void stop() {
			STUB.close();
		}

		@Test
		void betweenCallsRelationshipEndpointWithBothIdsAndDecodesBody() {
			UUID userId = UUID.randomUUID();
			UUID otherId = UUID.randomUUID();
			STUB.respond(200, "{\"friends\":true,\"blocked\":false}");

			Relationship result = relationships.between(userId, otherId);

			assertThat(result).isEqualTo(new Relationship(true, false));
			assertThat(STUB.requests()).singleElement().satisfies(request -> {
				assertThat(request.method()).isEqualTo("GET");
				assertThat(request.path()).isEqualTo("/internal/friends/relationship");
				assertThat(request.query()).contains("userId=" + userId).contains("otherId=" + otherId);
			});
		}

		@Test
		void betweenDecodesBlockedPair() {
			STUB.respond(200, "{\"friends\":false,\"blocked\":true}");

			assertThat(relationships.between(UUID.randomUUID(), UUID.randomUUID()))
					.isEqualTo(new Relationship(false, true));
		}

		@Test
		void betweenIgnoresUnknownFields() {
			STUB.respond(200, "{\"friends\":true,\"blocked\":false,\"since\":\"2026-11-10\"}");

			assertThat(relationships.between(UUID.randomUUID(), UUID.randomUUID()))
					.isEqualTo(new Relationship(true, false));
		}

		@Test
		void friendIdsCallsIdsEndpointAndDecodesList() {
			UUID userId = UUID.randomUUID();
			UUID a = UUID.randomUUID();
			UUID b = UUID.randomUUID();
			STUB.respond(200, "{\"friendIds\":[\"" + a + "\",\"" + b + "\"]}");

			List<UUID> result = relationships.friendIds(userId);

			assertThat(result).containsExactly(a, b);
			assertThat(STUB.requests()).singleElement().satisfies(request -> {
				assertThat(request.path()).isEqualTo("/internal/friends/ids");
				assertThat(request.query()).isEqualTo("userId=" + userId);
			});
		}

		@Test
		void friendIdsReturnsEmptyListWhenUserHasNoFriends() {
			STUB.respond(200, "{\"friendIds\":[]}");

			assertThat(relationships.friendIds(UUID.randomUUID())).isEmpty();
		}

		@Test
		void serverErrorBecomesDependencyUnavailable() {
			STUB.respond(500, "{\"code\":\"INTERNAL\"}");

			assertUnavailable(() -> relationships.between(UUID.randomUUID(), UUID.randomUUID()));
			assertUnavailable(() -> relationships.friendIds(UUID.randomUUID()));
		}

		@Test
		void clientErrorBecomesDependencyUnavailable() {
			STUB.respond(400, "{\"code\":\"INVALID_REQUEST\"}");
			assertUnavailable(() -> relationships.between(UUID.randomUUID(), UUID.randomUUID()));

			STUB.respond(404, "");
			assertUnavailable(() -> relationships.friendIds(UUID.randomUUID()));
		}

		@Test
		void malformedBodyBecomesDependencyUnavailable() {
			STUB.respond(200, "not json");

			assertUnavailable(() -> relationships.between(UUID.randomUUID(), UUID.randomUUID()));
		}

		@Test
		void emptyBodyBecomesDependencyUnavailable() {
			STUB.respond(200, "");
			assertUnavailable(() -> relationships.between(UUID.randomUUID(), UUID.randomUUID()));

			STUB.respond(200, "{}");
			assertUnavailable(() -> relationships.friendIds(UUID.randomUUID()));
		}

		@Test
		void slowResponseHitsReadTimeoutAndIsNotRetried() {
			STUB.respond(200, "{\"friends\":true,\"blocked\":false}");
			STUB.delay(2_000);

			long start = System.nanoTime();
			assertUnavailable(() -> relationships.between(UUID.randomUUID(), UUID.randomUUID()));
			long elapsedMillis = (System.nanoTime() - start) / 1_000_000;

			// read-timeout is 500 ms in this test: the call must give up well before the 2 s response.
			assertThat(elapsedMillis).isLessThan(1_800);
			// Feign's default Retryer.NEVER_RETRY: exactly one request reached friend-service.
			assertThat(STUB.requests()).hasSize(1);
		}

		private static void assertUnavailable(Runnable call) {
			assertThatThrownBy(call::run).isInstanceOfSatisfying(ServiceException.class, ex -> {
				assertThat(ex.status()).isEqualTo(503);
				assertThat(ex.code()).isEqualTo("DEPENDENCY_UNAVAILABLE");
				assertThat(ex.getMessage()).isEqualTo("friend-service is unavailable");
			});
		}

		private static FriendServiceStub startStub() {
			try {
				return new FriendServiceStub();
			}
			catch (IOException ex) {
				throw new UncheckedIOException(ex);
			}
		}
}
