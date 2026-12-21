package com.hwymin.notification.infrastructure.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.UUID;

/**
 * OpenFeign client for friend-service's internal API. {@code url} = {@code clients.friend-service-url}; empty means
 * "resolve friend-service through Eureka". Timeouts: {@code spring.cloud.openfeign.client.config.friend-service}.
 */
@FeignClient(name = "friend-service", url = "${clients.friend-service-url:}")
interface FriendFeignClient {

	record FriendIds(List<UUID> friendIds) {
	}

	@GetMapping("/internal/friends/ids")
	FriendIds friendIds(@RequestParam("userId") UUID userId);
}
