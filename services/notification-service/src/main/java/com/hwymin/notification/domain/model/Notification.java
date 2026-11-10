package com.hwymin.notification.domain.model;

import java.time.Instant;
import java.util.UUID;

public record Notification(UUID id, UUID recipientId, UUID lastActorId, int actorCount, NotificationType type,
		SubjectType subjectType, UUID subjectId, String actorName, String actorAvatarUrl, Instant readAt,
		Instant createdAt, Instant updatedAt) {
}
