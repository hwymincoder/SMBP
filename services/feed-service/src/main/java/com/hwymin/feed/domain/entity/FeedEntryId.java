package com.hwymin.feed.domain.entity;

import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

public class FeedEntryId implements Serializable {

	private UUID userId;
	private UUID postId;

	protected FeedEntryId() {
	}

	public FeedEntryId(UUID userId, UUID postId) {
		this.userId = userId;
		this.postId = postId;
	}

	@Override
	public boolean equals(Object o) {
		return o instanceof FeedEntryId other && Objects.equals(userId, other.userId)
				&& Objects.equals(postId, other.postId);
	}

	@Override
	public int hashCode() {
		return Objects.hash(userId, postId);
	}
}
