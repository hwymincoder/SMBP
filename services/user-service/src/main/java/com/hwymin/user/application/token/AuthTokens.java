package com.hwymin.user.application.token;

import java.time.Duration;

/** Kết quả đăng nhập / làm mới: access token (JWT) dùng gọi API, refresh token (chuỗi ngẫu nhiên) dùng xin cặp mới. */
public record AuthTokens(String accessToken, Duration accessTokenTtl, String refreshToken) {
}
