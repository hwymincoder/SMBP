package com.hwymin.feed.domain.repository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface FeedbackStore {

	enum Type {
		HIDE,
		REPORT
	}

	Optional<UUID> authorOf(UUID viewerId, UUID postId);

	boolean add(UUID viewerId, UUID postId, Type type);

	boolean remove(UUID viewerId, UUID postId, Type type);

	void snooze(UUID viewerId, UUID authorId, Instant until);

	boolean unsnooze(UUID viewerId, UUID authorId);
}
