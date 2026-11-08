package com.hwymin.feed.domain.port;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;

public interface EngagementReader {

	record ReactionSummary(Map<String, Long> counts, long total, String viewerReaction) {
	}

	Map<UUID, ReactionSummary> reactions(Collection<UUID> postIds, UUID viewerId);

	Map<UUID, Integer> commentCounts(Collection<UUID> postIds);
}
