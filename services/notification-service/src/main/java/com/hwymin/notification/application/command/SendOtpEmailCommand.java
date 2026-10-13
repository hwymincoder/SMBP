package com.hwymin.notification.application.command;

import java.time.Instant;
import java.util.UUID;

public record SendOtpEmailCommand(UUID eventId, String email, String otp, Instant expiresAt) {
}
