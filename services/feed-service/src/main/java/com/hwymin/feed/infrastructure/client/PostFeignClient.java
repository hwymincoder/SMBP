package com.hwymin.feed.infrastructure.client;

import com.hwymin.feed.domain.port.PostCatalog.Post;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

/**
 * OpenFeign client for post-service's internal API. {@code url} = {@code clients.post-service-url}; empty means
 * "resolve post-service through Eureka". Timeouts: {@code spring.cloud.openfeign.client.config.post-service}.
 */
@FeignClient(name = "post-service", url = "${clients.post-service-url:}")
interface PostFeignClient {

	record BatchRequest(Collection<UUID> postIds) {
	}

	record BatchResponse(List<Post> posts) {
	}

	@PostMapping("/internal/posts/batch")
	BatchResponse batch(@RequestBody BatchRequest request);
}
