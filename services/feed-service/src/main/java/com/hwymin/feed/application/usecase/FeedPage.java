package com.hwymin.feed.application.usecase;

import com.hwymin.feed.domain.port.EngagementReader;
import com.hwymin.feed.domain.port.PostCatalog;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record FeedPage(List<Item> items, String nextCursor) {

	public record Author(UUID id, String displayName, String avatarUrl) {
	}

	public record Item(UUID postId, Author author, String content, String visibility, List<PostCatalog.Media> media,
			EngagementReader.ReactionSummary reactions, int commentCount, String source, Instant createdAt) {
	}
}
