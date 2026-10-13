package com.hwymin.user.domain.event;

import java.time.Instant;
import java.util.UUID;

/**
 * Payload của {@code user.verification.requested.v1}: user-service phát và sở hữu hợp đồng này, notification-service
 * đọc để gửi email. Chứa OTP dạng rõ vì bên gửi email cần nó; đừng log payload của topic này.
 */
public record VerificationRequestedPayload(UUID userId, String email, String otp, Instant expiresAt) {
}
