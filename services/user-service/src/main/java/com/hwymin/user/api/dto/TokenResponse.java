package com.hwymin.user.api.dto;

/** tokenType luôn "Bearer"; expiresIn = số giây access token còn sống. */
public record TokenResponse(String accessToken, String tokenType, long expiresIn, String refreshToken) {
}
