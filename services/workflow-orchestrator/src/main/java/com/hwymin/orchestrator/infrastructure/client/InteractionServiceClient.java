package com.hwymin.orchestrator.infrastructure.client;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.web.client.RestClient;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class InteractionServiceClient {

	record Summary(UUID targetId, long total) {
	}

	record Count(long count) {
	}

	private final RestClient rest;

	public InteractionServiceClient(RestClient rest) {
		this.rest = rest;
	}

	public Map<String, Long> reactionCounts(List<String> postIds) {
		Map<String, Long> counts = new HashMap<>();
		if (postIds.isEmpty()) {
			return counts;
		}
		List<Map<String, String>> targets = postIds.stream()
				.map(id -> Map.of("targetType", "POST", "targetId", id)).toList();
		List<Summary> summaries = ServiceCalls.call("interaction-service", () -> rest.post()
				.uri("/internal/reactions/summary").body(Map.of("targets", targets)).retrieve()
				.onStatus(status -> status.isError(), (request, result) -> {
					throw ServiceCalls.failureFor("interaction-service", result, false);
				})
				.body(new ParameterizedTypeReference<List<Summary>>() {
				}));
		summaries.forEach(s -> counts.put(s.targetId().toString(), s.total()));
		return counts;
	}

	public long affinity(UUID userId, UUID authorId, int days) {
		return ServiceCalls.call("interaction-service", () -> rest.get()
				.uri(uri -> uri.path("/internal/reactions/affinity").queryParam("userId", userId)
						.queryParam("authorId", authorId).queryParam("days", days).build())
				.retrieve()
				.onStatus(status -> status.isError(), (request, result) -> {
					throw ServiceCalls.failureFor("interaction-service", result, false);
				})
				.body(Count.class)).count();
	}
}
