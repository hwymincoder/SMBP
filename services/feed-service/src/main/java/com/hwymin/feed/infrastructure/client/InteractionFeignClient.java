package com.hwymin.feed.infrastructure.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * OpenFeign client for interaction-service's internal API. {@code url} = {@code clients.interaction-service-url};
 * empty means "resolve interaction-service through Eureka". Timeouts:
 * {@code spring.cloud.openfeign.client.config.interaction-service}.
 */
@FeignClient(name = "interaction-service", url = "${clients.interaction-service-url:}")
interface InteractionFeignClient {

	record Target(String targetType, UUID targetId) {
	}

	record SummaryRequest(UUID viewerId, List<Target> targets) {
	}

	record Summary(UUID targetId, Map<String, Long> counts, long total, String viewerReaction) {
	}

	@PostMapping("/internal/reactions/summary")
	List<Summary> summary(@RequestBody SummaryRequest request);
}
