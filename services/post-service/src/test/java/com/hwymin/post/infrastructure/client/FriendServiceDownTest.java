package com.hwymin.post.infrastructure.client;

import com.hwymin.post.application.exception.ServiceException;
import com.hwymin.post.domain.port.RelationshipPort;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.io.IOException;
import java.net.ServerSocket;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** friend-service not running at all (connection refused) must also map to 503, not leak a Feign exception. */
@SpringBootTest(classes = FriendFeignTestApplication.class)
class FriendServiceDownTest {

		@DynamicPropertySource
		static void properties(DynamicPropertyRegistry registry) throws IOException {
			for (String property : FriendFeignTestApplication.COMMON_PROPERTIES) {
				String[] kv = property.split("=", 2);
				registry.add(kv[0], () -> kv[1]);
			}
			int freePort;
			try (ServerSocket socket = new ServerSocket(0)) {
				freePort = socket.getLocalPort();
			}
			registry.add("clients.friend-service-url", () -> "http://localhost:" + freePort);
		}

		@Autowired
		private RelationshipPort relationships;

		@Test
		void connectionRefusedBecomesDependencyUnavailable() {
			assertThatThrownBy(() -> relationships.between(UUID.randomUUID(), UUID.randomUUID()))
					.isInstanceOfSatisfying(ServiceException.class, ex -> assertThat(ex.status()).isEqualTo(503));
			assertThatThrownBy(() -> relationships.friendIds(UUID.randomUUID()))
					.isInstanceOfSatisfying(ServiceException.class, ex -> assertThat(ex.code())
							.isEqualTo("DEPENDENCY_UNAVAILABLE"));
		}
}
