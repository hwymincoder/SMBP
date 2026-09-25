package com.hwymin.friend.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "friendship")
public class Friendship {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	// Chỉ là UUID, không có quan hệ/FK tới bảng user: người dùng thuộc user-service và DB khác.
	@Column(name = "user_id", nullable = false)
	private UUID userId;

	@Column(name = "friend_id", nullable = false)
	private UUID friendId;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	protected Friendship() {
	}

	public Friendship(UUID userId, UUID friendId) {
		this.userId = userId;
		this.friendId = friendId;
		this.createdAt = Instant.now();
	}

	public UUID getId() {
		return id;
	}

	public UUID getUserId() {
		return userId;
	}

	public UUID getFriendId() {
		return friendId;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}
}
