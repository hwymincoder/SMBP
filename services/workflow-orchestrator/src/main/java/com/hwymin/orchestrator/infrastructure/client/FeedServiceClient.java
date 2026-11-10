package com.hwymin.orchestrator.infrastructure.client;

import org.springframework.web.client.RestClient;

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

	public BulkInsertResult rankInsert(Map<String, Object> request) {
		return ServiceCalls.call("feed-service", () -> rest.post().uri("/internal/feed/backfill/rank-insert")
				.body(request)
				.retrieve()
				.onStatus(status -> status.isError(), (req, result) -> {
					throw ServiceCalls.failureFor("feed-service", result, false);
				})
				.body(BulkInsertResult.class));
	}

	public void confirm(UUID userAId, UUID userBId, long workflowKey) {
		ServiceCalls.call("feed-service", () -> rest.post().uri("/internal/feed/backfill/confirm")
				.body(Map.of("userAId", userAId, "userBId", userBId, "workflowKey", workflowKey))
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
