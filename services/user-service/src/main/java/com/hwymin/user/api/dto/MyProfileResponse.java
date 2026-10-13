package com.hwymin.user.api.dto;

import com.hwymin.user.domain.entity.User;

import java.time.Instant;
import java.util.UUID;

/** Hồ sơ của chính mình: có email và trạng thái tài khoản. */
public record MyProfileResponse(UUID id, String email, String displayName, String bio, String avatarUrl,
		String userType, boolean emailVerified, Instant createdAt) {

	public static MyProfileResponse of(User user) {
		return new MyProfileResponse(user.getId(), user.getEmail(), user.getDisplayName(), user.getBio(),
				user.getAvatarUrl(), user.getUserType().name(), user.isEmailVerified(), user.getCreatedAt());
	}
}
