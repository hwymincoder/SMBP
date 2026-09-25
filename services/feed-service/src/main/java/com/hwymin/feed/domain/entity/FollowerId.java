package com.hwymin.feed.domain.entity;

import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

public class FollowerId implements Serializable {

	private UUID followerId;
	private UUID followeeId;

	protected FollowerId() {
	}

	@Override
	public boolean equals(Object o) {
		return o instanceof FollowerId other && Objects.equals(followerId, other.followerId)
				&& Objects.equals(followeeId, other.followeeId);
	}

	@Override
	public int hashCode() {
		return Objects.hash(followerId, followeeId);
	}
}
