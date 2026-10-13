package com.hwymin.user.api.dto;

public record ResetPasswordRequest(String email, String otp, String newPassword) {
}
