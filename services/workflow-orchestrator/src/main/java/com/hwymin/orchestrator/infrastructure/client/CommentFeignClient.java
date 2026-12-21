package com.hwymin.orchestrator.infrastructure.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * OpenFeign client for comment-service's internal API. {@code url} = {@code backfill.comment-service-url}; empty
 * means "resolve comment-service through Eureka". Timeouts: {@code spring.cloud.openfeign.client.config.default}.
 */
@FeignClient(name = "comment-service", url = "${backfill.comment-service-url:}")
interface CommentFeignClient {

	record CountsRequest(List<String> postIds) {
	}

	record Counts(Map<String, Long> counts) {
	}

	record Count(long count) {
	}

	@PostMapping("/internal/comments/counts")
	Counts counts(@RequestBody CountsRequest request);

	@GetMapping("/internal/comments/affinity")
	Count affinity(@RequestParam("userId") UUID userId, @RequestParam("authorId") UUID authorId,
			@RequestParam("days") int days);
}
