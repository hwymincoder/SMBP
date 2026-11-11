package com.hwymin.comment.infrastructure.client;

import com.hwymin.comment.domain.port.PostLookup.PostInfo;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.UUID;

/**
 * OpenFeign client for post-service's internal API ({@code /internal/posts/**}).
 *
 * <p>{@code url} comes from {@code clients.post-service-url}: set (the default) means a direct call, empty means
 * {@code post-service} is resolved through Eureka + Spring Cloud LoadBalancer. Timeouts live in application.yml
 * ({@code spring.cloud.openfeign.client.config.post-service}). Only {@link PostServiceClient} uses this interface.
 */
@FeignClient(name = "post-service", url = "${clients.post-service-url:}")
interface PostFeignClient {

	@GetMapping("/internal/posts/{postId}")
	PostInfo post(@PathVariable("postId") UUID postId, @RequestParam("viewerId") UUID viewerId);
}
