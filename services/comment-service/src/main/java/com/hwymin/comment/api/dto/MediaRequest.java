package com.hwymin.comment.api.dto;

import java.util.UUID;

/** mediaType bỏ trống thì mặc định IMAGE. */
public record MediaRequest(UUID mediaId, String url, String mediaType, Integer width, Integer height) {
}
