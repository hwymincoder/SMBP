package com.hwymin.interaction.infrastructure.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.UUID;

/**
 * OpenFeign client for post-service's internal API. {@code url} = {@code clients.post-service-url}; empty means
 * "resolve post-service through Eureka". Timeouts: {@code spring.cloud.openfeign.client.config.post-service}.
 */
@FeignClient(name = "post-service", url = "${clients.post-service-url:}")
interface PostFeignClient {

	record PostInfo(UUID authorId, boolean viewable) {
	}

	@GetMapping("/internal/posts/{postId}")
	PostInfo post(@PathVariable("postId") UUID postId, @RequestParam("viewerId") UUID viewerId);
}
