package com.hwymin.comment.api.dto;

import com.hwymin.comment.domain.entity.CommentMedia;

import java.util.UUID;

public record MediaResponse(UUID mediaId, String url, String mediaType, Integer width, Integer height) {

	public static MediaResponse of(CommentMedia media) {
		return new MediaResponse(media.getMediaId(), media.getUrl(), media.getMediaType(), media.getWidth(),
				media.getHeight());
	}
}
