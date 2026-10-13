package com.hwymin.notification.infrastructure.messaging.dto;

import java.time.Instant;
import java.util.UUID;

/** Payload của user.passwordreset.requested.v1 - hợp đồng do user-service sở hữu, service này chỉ đọc. */
public record PasswordResetRequested(UUID userId, String email, String otp, Instant expiresAt) {
}
