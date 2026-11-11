package com.hwymin.feed.infrastructure.client;

import com.hwymin.feed.domain.port.EngagementReader;
import feign.FeignException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Adapter from the {@link EngagementReader} port to interaction-service (reactions) and comment-service (comment
 * counts), over OpenFeign. Engagement only decorates the feed: on failure the feed is served without it.
 */
@Component
class EngagementServiceClient implements EngagementReader {

	private static final Logger log = LoggerFactory.getLogger(EngagementServiceClient.class);

	private final InteractionFeignClient interactions;
	private final CommentFeignClient comments;

	EngagementServiceClient(InteractionFeignClient interactions, CommentFeignClient comments) {
		this.interactions = interactions;
		this.comments = comments;
	}

	@Override
	public Map<UUID, ReactionSummary> reactions(Collection<UUID> postIds, UUID viewerId) {
		try {
			List<InteractionFeignClient.Target> targets = postIds.stream()
					.map(id -> new InteractionFeignClient.Target("POST", id)).toList();
			List<InteractionFeignClient.Summary> summaries = interactions
					.summary(new InteractionFeignClient.SummaryRequest(viewerId, targets));
			Map<UUID, ReactionSummary> result = new HashMap<>();
			if (summaries != null) {
				summaries.forEach(s -> result.put(s.targetId(),
						new ReactionSummary(s.counts(), s.total(), s.viewerReaction())));
			}
			return result;
		}
		catch (FeignException ex) {
			log.warn("Could not load reaction summaries: {}", ex.toString());
			return Map.of();
		}
	}

	@Override
	public Map<UUID, Integer> commentCounts(Collection<UUID> postIds) {
		try {
			CommentFeignClient.Counts result = comments.counts(new CommentFeignClient.CountsRequest(postIds));
			return result == null || result.counts() == null ? Map.of() : result.counts();
		}
		catch (FeignException ex) {
			log.warn("Could not load comment counts: {}", ex.toString());
			return Map.of();
		}
	}
}
