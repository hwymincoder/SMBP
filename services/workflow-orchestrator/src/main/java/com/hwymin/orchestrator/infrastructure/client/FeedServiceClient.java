package com.hwymin.orchestrator.infrastructure.client;

import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public class FeedServiceClient {

	public record BulkInsertResult(int inserted, int skipped) {
	}

	record DeleteResult(int deleted) {
	}

	private final RestClient rest;

	public FeedServiceClient(RestClient rest) {
		this.rest = rest;
	}

	public BulkInsertResult bulkInsert(UUID userId, UUID authorId, List<UUID> postIds, long workflowKey) {
		return ServiceCalls.call("feed-service", () -> rest.post().uri("/internal/feed/bulk-insert")
				.body(Map.of("userId", userId, "authorId", authorId, "postIds", postIds, "workflowKey", workflowKey))
				.retrieve()
				.onStatus(status -> status.isError(), (request, result) -> {
					throw ServiceCalls.failureFor("feed-service", result, false);
				})
				.body(BulkInsertResult.class));
	}

	/** 409 ở đây là quy tắc nghiệp vụ từ chối (user bị khoá), nên thành BusinessFailure thay vì lỗi vĩnh viễn. */
	public void confirm(UUID userId, long workflowKey) {
		ServiceCalls.call("feed-service", () -> rest.post().uri("/internal/feed/backfill/confirm")
				.body(Map.of("userId", userId, "workflowKey", workflowKey))
				.retrieve()
				.onStatus(status -> status.isError(), (request, result) -> {
					throw ServiceCalls.failureFor("feed-service", result, true);
				})
				.toBodilessEntity());
	}

	public int deleteEntries(long workflowKey) {
		return ServiceCalls.call("feed-service", () -> rest.delete()
				.uri(uri -> uri.path("/internal/feed/entries").queryParam("workflowKey", workflowKey).build())
				.retrieve()
				.onStatus(status -> status.isError(), (request, result) -> {
					throw ServiceCalls.failureFor("feed-service", result, false);
				})
				.body(DeleteResult.class)).deleted();
	}
}
