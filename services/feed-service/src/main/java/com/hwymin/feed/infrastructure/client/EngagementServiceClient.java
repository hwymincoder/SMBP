package com.hwymin.feed.infrastructure.client;

import com.hwymin.feed.domain.port.EngagementReader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Component
class EngagementServiceClient implements EngagementReader {

	private static final Logger log = LoggerFactory.getLogger(EngagementServiceClient.class);

	record Summary(UUID targetId, Map<String, Long> counts, long total, String viewerReaction) {
	}

	record Counts(Map<UUID, Integer> counts) {
	}

	private final RestClient interactionRestClient;
	private final RestClient commentRestClient;

	EngagementServiceClient(RestClient interactionRestClient, RestClient commentRestClient) {
		this.interactionRestClient = interactionRestClient;
		this.commentRestClient = commentRestClient;
	}

	@Override
	public Map<UUID, ReactionSummary> reactions(Collection<UUID> postIds, UUID viewerId) {
		try {
			List<Map<String, Object>> targets = postIds.stream()
					.map(id -> Map.<String, Object>of("targetType", "POST", "targetId", id)).toList();
			List<Summary> summaries = interactionRestClient.post().uri("/internal/reactions/summary")
					.body(Map.of("viewerId", viewerId, "targets", targets)).retrieve()
					.body(new ParameterizedTypeReference<List<Summary>>() {
					});
			Map<UUID, ReactionSummary> result = new HashMap<>();
			summaries.forEach(s -> result.put(s.targetId(), new ReactionSummary(s.counts(), s.total(), s.viewerReaction())));
			return result;
		}
		catch (RestClientException ex) {
			log.warn("Could not load reaction summaries: {}", ex.toString());
			return Map.of();
		}
	}

	@Override
	public Map<UUID, Integer> commentCounts(Collection<UUID> postIds) {
		try {
			return commentRestClient.post().uri("/internal/comments/counts").body(Map.of("postIds", postIds)).retrieve()
					.body(Counts.class).counts();
		}
		catch (RestClientException ex) {
			log.warn("Could not load comment counts: {}", ex.toString());
			return Map.of();
		}
	}
}
