package com.hwymin.post.api.dto;

import com.hwymin.post.domain.entity.Media;

import java.util.UUID;

public record MediaResponse(UUID mediaId, String url, String mediaType, String contentType, long sizeBytes) {

		public static MediaResponse of(Media media) {
			return new MediaResponse(media.getId(), media.getUrl(), media.getMediaType(), media.getContentType(),
					media.getSizeBytes());
		}
}
