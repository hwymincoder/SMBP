package com.hwymin.post.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "post_media")
public class PostMedia {

		@Id
		@GeneratedValue(strategy = GenerationType.UUID)
		private UUID id;

		@Column(name = "post_id", nullable = false)
		private UUID postId;

		@Column(name = "media_id", nullable = false)
		private UUID mediaId;

		@Column(name = "media_type", nullable = false)
		private String mediaType;

		@Column(name = "display_order", nullable = false)
		private short displayOrder;

		@Column(name = "created_at", nullable = false)
		private Instant createdAt;

		protected PostMedia() {
		}

		public PostMedia(UUID postId, UUID mediaId, String mediaType, short displayOrder) {
			this.postId = postId;
			this.mediaId = mediaId;
			this.mediaType = mediaType;
			this.displayOrder = displayOrder;
			this.createdAt = Instant.now();
		}

		public UUID getPostId() {
			return postId;
		}

		public UUID getMediaId() {
			return mediaId;
		}

		public short getDisplayOrder() {
			return displayOrder;
		}
}
