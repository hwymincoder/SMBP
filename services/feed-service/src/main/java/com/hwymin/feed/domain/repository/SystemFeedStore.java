package com.hwymin.feed.domain.repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface SystemFeedStore {

	record SystemEntry(UUID postId, UUID authorId, Instant postCreatedAt, double score) {
	}

	void add(UUID postId, UUID authorId, Instant postCreatedAt);

	void remove(UUID postId);

	void addEngagement(UUID postId, int delta);

	int refreshScores();

	List<SystemEntry> page(Double beforeScore, Instant beforeCreatedAt, UUID beforePost, int limit);
}
