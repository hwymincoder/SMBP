package com.hwymin.user.api.dto;

/** Dùng cho cả làm mới token và đăng xuất. */
public record RefreshTokenRequest(String refreshToken) {
}
