package com.hwymin.post.api.dto;

import com.hwymin.post.application.usecase.StoryDetails;

import java.time.Instant;
import java.util.UUID;

public record StoryResponse(UUID storyId, UUID authorId, String caption, String visibility, MediaResponse media,
		Instant createdAt, Instant expiresAt) {

		public static StoryResponse of(StoryDetails details) {
			return new StoryResponse(details.story().getId(), details.story().getAuthorId(), details.story().getCaption(),
					details.story().getVisibility().name(), MediaResponse.of(details.media()),
					details.story().getCreatedAt(), details.story().getExpiresAt());
		}
}
