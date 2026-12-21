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
@Table(name = "story_media")
public class StoryMedia {

		@Id
		@GeneratedValue(strategy = GenerationType.UUID)
		private UUID id;

		@Column(name = "story_id", nullable = false)
		private UUID storyId;

		@Column(name = "media_id", nullable = false)
		private UUID mediaId;

		@Column(name = "media_type", nullable = false)
		private String mediaType;

		@Column(name = "created_at", nullable = false)
		private Instant createdAt;

		protected StoryMedia() {
		}

		public StoryMedia(UUID storyId, UUID mediaId, String mediaType) {
			this.storyId = storyId;
			this.mediaId = mediaId;
			this.mediaType = mediaType;
			this.createdAt = Instant.now();
		}

		public UUID getStoryId() {
			return storyId;
		}

		public UUID getMediaId() {
			return mediaId;
		}
}
