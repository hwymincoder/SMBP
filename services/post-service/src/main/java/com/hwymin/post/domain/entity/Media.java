package com.hwymin.post.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "media")
public class Media {

		public static final String IMAGE = "IMAGE";

		@Id
		private UUID id;

		@Column(name = "owner_id", nullable = false)
		private UUID ownerId;

		@Column(name = "object_key", nullable = false)
		private String objectKey;

		@Column(nullable = false)
		private String url;

		@Column(name = "media_type", nullable = false)
		private String mediaType;

		@Column(name = "content_type", nullable = false)
		private String contentType;

		@Column(name = "size_bytes", nullable = false)
		private long sizeBytes;

		@Column(name = "created_at", nullable = false)
		private Instant createdAt;

		protected Media() {
		}

		public Media(UUID id, UUID ownerId, String objectKey, String url, String contentType, long sizeBytes) {
			this.id = id;
			this.ownerId = ownerId;
			this.objectKey = objectKey;
			this.url = url;
			this.mediaType = IMAGE;
			this.contentType = contentType;
			this.sizeBytes = sizeBytes;
			this.createdAt = Instant.now();
		}

		public UUID getId() {
			return id;
		}

		public UUID getOwnerId() {
			return ownerId;
		}

		public String getUrl() {
			return url;
		}

		public String getMediaType() {
			return mediaType;
		}

		public String getContentType() {
			return contentType;
		}

		public long getSizeBytes() {
			return sizeBytes;
		}
}
