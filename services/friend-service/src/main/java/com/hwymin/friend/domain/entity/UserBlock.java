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
@Table(name = "user_block")
public class UserBlock {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@Column(name = "blocker_id", nullable = false)
	private UUID blockerId;

	@Column(name = "blocked_id", nullable = false)
	private UUID blockedId;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	protected UserBlock() {
	}

	public UserBlock(UUID blockerId, UUID blockedId) {
		this.blockerId = blockerId;
		this.blockedId = blockedId;
		this.createdAt = Instant.now();
	}

	public UUID getBlockerId() {
		return blockerId;
	}

	public UUID getBlockedId() {
		return blockedId;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}
}
