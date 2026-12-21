package com.hwymin.orchestrator.infrastructure.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Map;
import java.util.UUID;

/**
 * OpenFeign client for feed-service's internal backfill API. {@code url} = {@code backfill.feed-service-url}; empty
 * means "resolve feed-service through Eureka". Timeouts: {@code spring.cloud.openfeign.client.config.default}.
 */
@FeignClient(name = "feed-service", url = "${backfill.feed-service-url:}")
interface FeedFeignClient {

	record ConfirmRequest(UUID userAId, UUID userBId, long workflowKey) {
	}

	record DeleteResult(int deleted) {
	}

	@PostMapping("/internal/feed/backfill/rank-insert")
	FeedServiceClient.BulkInsertResult rankInsert(@RequestBody Map<String, Object> request);

	@PostMapping("/internal/feed/backfill/confirm")
	void confirm(@RequestBody ConfirmRequest request);

	@DeleteMapping("/internal/feed/entries")
	DeleteResult deleteEntries(@RequestParam("workflowKey") long workflowKey);
}
