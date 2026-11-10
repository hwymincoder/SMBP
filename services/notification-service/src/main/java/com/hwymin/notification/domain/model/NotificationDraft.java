package com.hwymin.notification.domain.model;

import java.util.UUID;

public record NotificationDraft(UUID recipientId, UUID actorId, NotificationType type, SubjectType subjectType,
		UUID subjectId) {
}
