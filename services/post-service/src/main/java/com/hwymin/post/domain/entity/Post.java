package com.hwymin.post.domain.entity;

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
@Table(name = "post")
public class Post {

		@Id
		@GeneratedValue(strategy = GenerationType.UUID)
		private UUID id;

		@Column(name = "author_id", nullable = false)
		private UUID authorId;

		private String content;

		@Enumerated(EnumType.STRING)
		@Column(nullable = false)
		private Visibility visibility;

		@Enumerated(EnumType.STRING)
		@Column(nullable = false)
		private PostStatus status;

		@Column(name = "created_at", nullable = false)
		private Instant createdAt;

		@Column(name = "updated_at", nullable = false)
		private Instant updatedAt;

		@Column(name = "deleted_at")
		private Instant deletedAt;

		protected Post() {
		}

		public Post(UUID authorId, String content, Visibility visibility) {
			this.authorId = authorId;
			this.content = content;
			this.visibility = visibility;
			this.status = PostStatus.ACTIVE;
			this.createdAt = Instant.now();
			this.updatedAt = this.createdAt;
		}

		public void update(String content, Visibility visibility) {
			this.content = content;
			this.visibility = visibility;
			this.updatedAt = Instant.now();
		}

		public void softDelete() {
			this.status = PostStatus.DELETED;
			this.deletedAt = Instant.now();
			this.updatedAt = this.deletedAt;
		}

		public boolean isActive() {
			return status == PostStatus.ACTIVE;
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

		public String getContent() {
			return content;
		}

		public Visibility getVisibility() {
			return visibility;
		}

		public PostStatus getStatus() {
			return status;
		}

		public Instant getCreatedAt() {
			return createdAt;
		}

		public Instant getUpdatedAt() {
			return updatedAt;
		}
}
