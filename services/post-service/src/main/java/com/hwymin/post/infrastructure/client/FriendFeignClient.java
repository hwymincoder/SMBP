package com.hwymin.post.infrastructure.client;

import com.hwymin.post.domain.port.RelationshipPort.Relationship;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.UUID;

/**
 * OpenFeign client for friend-service's internal API ({@code /internal/friends/**}).
 *
 * <p>{@code url} comes from {@code clients.friend-service-url}. When that property is set (the default in
 * application.yml) requests go straight to that address, so the service runs without Eureka. When it is set to
 * an empty value, Feign resolves {@code friend-service} through Eureka + Spring Cloud LoadBalancer.
 *
 * <p>Timeouts are set per client in application.yml ({@code spring.cloud.openfeign.client.config.friend-service}).
 * Feign does not retry by default ({@code Retryer.NEVER_RETRY}), which is what we want here.
 *
 * <p>Only {@link FriendServiceClient} uses this interface; use cases depend on the
 * {@link com.hwymin.post.domain.port.RelationshipPort} port and never see Feign.
 */
@FeignClient(name = "friend-service", url = "${clients.friend-service-url:}")
interface FriendFeignClient {

		@GetMapping("/internal/friends/relationship")
		Relationship relationship(@RequestParam("userId") UUID userId, @RequestParam("otherId") UUID otherId);

		@GetMapping("/internal/friends/ids")
		FriendIds friendIds(@RequestParam("userId") UUID userId);

		record FriendIds(List<UUID> friendIds) {
		}
}
