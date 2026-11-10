package com.hwymin.feed.domain.port;

import com.hwymin.feed.domain.ranking.Reason;
import com.hwymin.feed.domain.ranking.SocialContext;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public interface FeedSessionStore {

	record SessionItem(UUID postId, UUID authorId, String format, String source, double score, boolean seenBefore,
			List<Reason> reasons, SocialContext socialContext, Map<String, Double> features, String modelVersion) {
	}

	void save(UUID viewerId, UUID sessionId, int batch, List<SessionItem> items);

	Optional<List<SessionItem>> load(UUID viewerId, UUID sessionId, int batch);
}
