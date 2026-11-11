package com.hwymin.interaction.infrastructure.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.UUID;

/**
 * OpenFeign client for comment-service's internal API. {@code url} = {@code clients.comment-service-url}; empty
 * means "resolve comment-service through Eureka". Timeouts: {@code spring.cloud.openfeign.client.config.comment-service}.
 */
@FeignClient(name = "comment-service", url = "${clients.comment-service-url:}")
interface CommentFeignClient {

	record CommentInfo(UUID authorId) {
	}

	@GetMapping("/internal/comments/{commentId}")
	CommentInfo comment(@PathVariable("commentId") UUID commentId);
}
