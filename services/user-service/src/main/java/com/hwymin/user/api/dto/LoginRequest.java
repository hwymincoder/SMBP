package com.hwymin.user.api.dto;

/** deviceId tuỳ chọn: tên/mã thiết bị, lưu kèm refresh token. */
public record LoginRequest(String email, String password, String deviceId) {
}
