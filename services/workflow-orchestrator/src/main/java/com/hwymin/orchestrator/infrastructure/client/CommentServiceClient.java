package com.hwymin.orchestrator.infrastructure.client;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/** comment-service over OpenFeign, for the comment-signal worker. Failures are mapped by {@link ServiceCalls}. */
@Component
public class CommentServiceClient {

	private final CommentFeignClient comments;

	CommentServiceClient(CommentFeignClient comments) {
		this.comments = comments;
	}

	public Map<String, Long> commentCounts(List<String> postIds) {
		if (postIds.isEmpty()) {
			return Map.of();
		}
		return ServiceCalls.call("comment-service",
				() -> comments.counts(new CommentFeignClient.CountsRequest(postIds))).counts();
	}

	public long affinity(UUID userId, UUID authorId, int days) {
		return ServiceCalls.call("comment-service", () -> comments.affinity(userId, authorId, days)).count();
	}
}
