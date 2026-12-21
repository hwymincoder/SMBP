package com.hwymin.orchestrator.infrastructure.client;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;

/**
 * feed-service over OpenFeign, for the backfill workers. Failures are mapped by {@link ServiceCalls}; only
 * {@link #confirm} treats 409 as a business refusal (USER_BLOCKED → compensation).
 */
@Component
public class FeedServiceClient {

	public record BulkInsertResult(int inserted, int skipped) {
	}

	private final FeedFeignClient feed;

	FeedServiceClient(FeedFeignClient feed) {
		this.feed = feed;
	}

	public BulkInsertResult rankInsert(Map<String, Object> request) {
		return ServiceCalls.call("feed-service", () -> feed.rankInsert(request));
	}

	public void confirm(UUID userAId, UUID userBId, long workflowKey) {
		ServiceCalls.call("feed-service", () -> {
			feed.confirm(new FeedFeignClient.ConfirmRequest(userAId, userBId, workflowKey));
			return null;
		}, true);
	}

	public int deleteEntries(long workflowKey) {
		return ServiceCalls.call("feed-service", () -> feed.deleteEntries(workflowKey)).deleted();
	}
}
