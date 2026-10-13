package com.hwymin.user.api.dto;

import com.hwymin.user.domain.entity.User;

import java.util.UUID;

/** Hồ sơ người khác / kết quả tìm kiếm: không có email. */
public record PublicProfileResponse(UUID id, String displayName, String bio, String avatarUrl) {

	public static PublicProfileResponse of(User user) {
		return new PublicProfileResponse(user.getId(), user.getDisplayName(), user.getBio(), user.getAvatarUrl());
	}
}
