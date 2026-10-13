package com.hwymin.user.api.dto;

/** Trường null = giữ nguyên; bio/avatarUrl rỗng = xoá. */
public record UpdateProfileRequest(String displayName, String bio, String avatarUrl) {
}
