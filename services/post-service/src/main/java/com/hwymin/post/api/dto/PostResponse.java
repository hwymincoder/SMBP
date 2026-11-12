package com.hwymin.post.api.dto;

import com.hwymin.post.application.usecase.PostDetails;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record PostResponse(UUID postId, UUID authorId, String content, String visibility, List<MediaResponse> media,
		Instant createdAt, Instant updatedAt) {

		public static PostResponse of(PostDetails details) {
			return new PostResponse(details.post().getId(), details.post().getAuthorId(), details.post().getContent(),
					details.post().getVisibility().name(), details.media().stream().map(MediaResponse::of).toList(),
					details.post().getCreatedAt(), details.post().getUpdatedAt());
		}
}
