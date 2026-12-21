package com.hwymin.orchestrator.infrastructure.client;

import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** post-service over OpenFeign, for the backfill workers. Failures are mapped by {@link ServiceCalls}. */
@Component
public class PostServiceClient {

	public record Candidate(UUID postId, Instant createdAt) {
	}

	private final PostFeignClient posts;

	PostServiceClient(PostFeignClient posts) {
		this.posts = posts;
	}

	public List<Candidate> candidates(UUID authorId, int sinceDays, int limit) {
		return ServiceCalls.call("post-service", () -> posts.candidates(authorId, sinceDays, limit)).candidates();
	}
}
