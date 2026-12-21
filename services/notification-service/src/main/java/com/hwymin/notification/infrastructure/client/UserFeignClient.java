package com.hwymin.notification.infrastructure.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;
import java.util.UUID;

/**
 * OpenFeign client for user-service's internal API. {@code url} = {@code clients.user-service-url}; empty means
 * "resolve user-service through Eureka". Timeouts: {@code spring.cloud.openfeign.client.config.user-service}.
 */
@FeignClient(name = "user-service", url = "${clients.user-service-url:}")
interface UserFeignClient {

	record ProfilesRequest(List<UUID> userIds) {
	}

	record Profile(UUID id, String displayName, String avatarUrl) {
	}

	record Profiles(List<Profile> profiles) {
	}

	@PostMapping("/internal/users/profiles")
	Profiles profiles(@RequestBody ProfilesRequest request);
}
