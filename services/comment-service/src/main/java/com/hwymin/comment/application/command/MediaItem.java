package com.hwymin.comment.application.command;

import java.util.UUID;

/** Một ảnh đính kèm, đã upload ở nơi khác; width/height có thể NULL. */
public record MediaItem(UUID mediaId, String url, String mediaType, Integer width, Integer height) {
}
