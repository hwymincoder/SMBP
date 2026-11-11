package com.hwymin.orchestrator.infrastructure.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.UUID;

/**
 * OpenFeign client for interaction-service's internal API. {@code url} = {@code backfill.interaction-service-url};
 * empty means "resolve interaction-service through Eureka". Timeouts: {@code spring.cloud.openfeign.client.config.default}.
 */
@FeignClient(name = "interaction-service", url = "${backfill.interaction-service-url:}")
interface InteractionFeignClient {

	record Target(String targetType, String targetId) {
	}

	record SummaryRequest(List<Target> targets) {
	}

	record Summary(UUID targetId, long total) {
	}

	record Count(long count) {
	}

	@PostMapping("/internal/reactions/summary")
	List<Summary> summary(@RequestBody SummaryRequest request);

	@GetMapping("/internal/reactions/affinity")
	Count affinity(@RequestParam("userId") UUID userId, @RequestParam("authorId") UUID authorId,
			@RequestParam("days") int days);
}
