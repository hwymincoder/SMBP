package com.hwymin.orchestrator.infrastructure.client;

import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** interaction-service over OpenFeign, for the reaction-signal worker. Failures are mapped by {@link ServiceCalls}. */
@Component
public class InteractionServiceClient {

	private final InteractionFeignClient interactions;

	InteractionServiceClient(InteractionFeignClient interactions) {
		this.interactions = interactions;
	}

	public Map<String, Long> reactionCounts(List<String> postIds) {
		Map<String, Long> counts = new HashMap<>();
		if (postIds.isEmpty()) {
			return counts;
		}
		List<InteractionFeignClient.Target> targets = postIds.stream()
				.map(id -> new InteractionFeignClient.Target("POST", id)).toList();
		List<InteractionFeignClient.Summary> summaries = ServiceCalls.call("interaction-service",
				() -> interactions.summary(new InteractionFeignClient.SummaryRequest(targets)));
		summaries.forEach(s -> counts.put(s.targetId().toString(), s.total()));
		return counts;
	}

	public long affinity(UUID userId, UUID authorId, int days) {
		return ServiceCalls.call("interaction-service", () -> interactions.affinity(userId, authorId, days)).count();
	}
}
