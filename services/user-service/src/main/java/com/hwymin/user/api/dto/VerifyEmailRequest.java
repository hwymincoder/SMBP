package com.hwymin.user.api.dto;

public record VerifyEmailRequest(String email, String otp) {
}
