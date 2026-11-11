package com.hwymin.feed.infrastructure.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;

/**
 * OpenFeign client for comment-service's internal API. {@code url} = {@code clients.comment-service-url}; empty
 * means "resolve comment-service through Eureka". Timeouts: {@code spring.cloud.openfeign.client.config.comment-service}.
 */
@FeignClient(name = "comment-service", url = "${clients.comment-service-url:}")
interface CommentFeignClient {

	record CountsRequest(Collection<UUID> postIds) {
	}

	record Counts(Map<UUID, Integer> counts) {
	}

	@PostMapping("/internal/comments/counts")
	Counts counts(@RequestBody CountsRequest request);
}
