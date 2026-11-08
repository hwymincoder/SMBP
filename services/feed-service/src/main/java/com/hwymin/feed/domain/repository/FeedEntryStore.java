package com.hwymin.feed.domain.repository;

import com.hwymin.feed.domain.ranking.RankingPolicy;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface FeedEntryStore {

	record Entry(UUID postId, UUID authorId, String sourceType, Instant postCreatedAt, double rankKey) {
	}

	void insertRealtime(UUID userId, UUID postId, UUID authorId, String sourceType, Instant postCreatedAt);

	void insertRealtime(Collection<UUID> userIds, UUID postId, UUID authorId, Instant postCreatedAt);

	int insertBackfill(UUID userId, UUID authorId, List<RankingPolicy.Ranked> posts, UUID jobId);

	List<UUID> deleteByPost(UUID postId);

	List<UUID> deleteByPostExceptAuthor(UUID postId, UUID authorId);

	void deleteBetween(UUID a, UUID b);

	int deleteByJob(UUID jobId);

	List<Entry> page(UUID userId, Double beforeRank, UUID beforePost, int limit);
}
