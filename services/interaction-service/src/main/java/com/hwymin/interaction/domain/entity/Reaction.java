package com.hwymin.interaction.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "reactions")
public class Reaction {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@Column(name = "user_id", nullable = false)
	private UUID userId;

	@Column(name = "target_id", nullable = false)
	private UUID targetId;

	@Enumerated(EnumType.STRING)
	@Column(name = "target_type", nullable = false)
	private TargetType targetType;

	@Column(name = "target_owner_id", nullable = false)
	private UUID targetOwnerId;

	@Enumerated(EnumType.STRING)
	@Column(name = "reaction_type", nullable = false)
	private ReactionType reactionType;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	protected Reaction() {
	}

	public Reaction(UUID userId, TargetType targetType, UUID targetId, UUID targetOwnerId, ReactionType reactionType) {
		this.userId = userId;
		this.targetType = targetType;
		this.targetId = targetId;
		this.targetOwnerId = targetOwnerId;
		this.reactionType = reactionType;
		this.createdAt = Instant.now();
		this.updatedAt = this.createdAt;
	}

	public void change(ReactionType reactionType) {
		this.reactionType = reactionType;
		this.updatedAt = Instant.now();
	}

	public UUID getId() {
		return id;
	}

	public UUID getUserId() {
		return userId;
	}

	public UUID getTargetId() {
		return targetId;
	}

	public TargetType getTargetType() {
		return targetType;
	}

	public UUID getTargetOwnerId() {
		return targetOwnerId;
	}

	public ReactionType getReactionType() {
		return reactionType;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}
}
