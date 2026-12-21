package com.hwymin.post.infrastructure.client;

import com.hwymin.post.domain.port.RelationshipPort;
import com.hwymin.post.domain.port.RelationshipPort.Relationship;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * With {@code clients.friend-service-url} empty, the Feign client resolves the name {@code friend-service}
 * through service discovery + Spring Cloud LoadBalancer (Eureka in production; here the simple discovery client
 * stands in for Eureka with one instance pointing at the fake friend-service).
 */
@SpringBootTest(classes = FriendFeignTestApplication.class)
class FriendFeignDiscoveryTest {

		private static final FriendServiceStub STUB = startStub();

		@DynamicPropertySource
		static void properties(DynamicPropertyRegistry registry) {
			for (String property : FriendFeignTestApplication.COMMON_PROPERTIES) {
				String[] kv = property.split("=", 2);
				registry.add(kv[0], () -> kv[1]);
			}
			registry.add("clients.friend-service-url", () -> "");
			registry.add("spring.cloud.discovery.client.simple.instances.friend-service[0].uri", STUB::url);
		}

		@Autowired
		private RelationshipPort relationships;

		@AfterAll
		static void stop() {
			STUB.close();
		}

		@Test
		void resolvesFriendServiceByNameThroughLoadBalancer() {
			UUID userId = UUID.randomUUID();
			UUID otherId = UUID.randomUUID();
			STUB.respond(200, "{\"friends\":true,\"blocked\":false}");

			assertThat(relationships.between(userId, otherId)).isEqualTo(new Relationship(true, false));
			assertThat(STUB.requests()).singleElement().satisfies(request -> {
				assertThat(request.path()).isEqualTo("/internal/friends/relationship");
				assertThat(request.query()).contains("userId=" + userId).contains("otherId=" + otherId);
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
