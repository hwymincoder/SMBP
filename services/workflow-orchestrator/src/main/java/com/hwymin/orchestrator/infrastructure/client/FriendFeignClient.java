package com.hwymin.orchestrator.infrastructure.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.UUID;

/**
 * OpenFeign client for friend-service's internal API. {@code url} = {@code backfill.friend-service-url}; empty means
 * "resolve friend-service through Eureka". Timeouts: {@code spring.cloud.openfeign.client.config.default}.
 */
@FeignClient(name = "friend-service", url = "${backfill.friend-service-url:}")
interface FriendFeignClient {

	record Count(long count) {
	}

	@GetMapping("/internal/friends/mutual-count")
	Count mutualCount(@RequestParam("userId") UUID userId, @RequestParam("friendId") UUID friendId);
}
