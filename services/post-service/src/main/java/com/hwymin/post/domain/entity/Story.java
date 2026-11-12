package com.hwymin.post.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "story")
public class Story {

		public static final Duration LIFETIME = Duration.ofHours(24);

		@Id
		@GeneratedValue(strategy = GenerationType.UUID)
		private UUID id;

		@Column(name = "author_id", nullable = false)
		private UUID authorId;

		private String caption;

		@Enumerated(EnumType.STRING)
		@Column(nullable = false)
		private Visibility visibility;

		@Column(name = "created_at", nullable = false)
		private Instant createdAt;

		@Column(name = "expires_at", nullable = false)
		private Instant expiresAt;

		@Column(name = "deleted_at")
		private Instant deletedAt;

		protected Story() {
		}

		public Story(UUID authorId, String caption, Visibility visibility) {
			this.authorId = authorId;
			this.caption = caption;
			this.visibility = visibility;
			this.createdAt = Instant.now();
			this.expiresAt = createdAt.plus(LIFETIME);
		}

		public void softDelete() {
			this.deletedAt = Instant.now();
		}

		public boolean isDeleted() {
			return deletedAt != null;
		}

		public boolean isAuthor(UUID userId) {
			return authorId.equals(userId);
		}

		public UUID getId() {
			return id;
		}

		public UUID getAuthorId() {
			return authorId;
		}

		public String getCaption() {
			return caption;
		}

		public Visibility getVisibility() {
			return visibility;
		}

		public Instant getCreatedAt() {
			return createdAt;
		}

		public Instant getExpiresAt() {
			return expiresAt;
		}
}
