package com.hwymin.orchestrator.infrastructure.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.UUID;

/**
 * OpenFeign client for post-service's internal API. {@code url} = {@code backfill.post-service-url}; empty means
 * "resolve post-service through Eureka". Timeouts: {@code spring.cloud.openfeign.client.config.default}.
 */
@FeignClient(name = "post-service", url = "${backfill.post-service-url:}")
interface PostFeignClient {

	record CandidatesResponse(List<PostServiceClient.Candidate> candidates) {
	}

	@GetMapping("/internal/posts/backfill/candidates")
	CandidatesResponse candidates(@RequestParam("authorId") UUID authorId, @RequestParam("sinceDays") int sinceDays,
			@RequestParam("limit") int limit);
}
