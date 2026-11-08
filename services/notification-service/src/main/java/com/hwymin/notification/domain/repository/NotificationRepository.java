package com.hwymin.notification.domain.repository;

import com.hwymin.notification.domain.model.Notification;
import com.hwymin.notification.domain.model.NotificationDraft;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface NotificationRepository {

	Notification upsert(NotificationDraft draft, String groupKey, String actorName, String actorAvatarUrl);

	List<Notification> findPage(UUID recipientId, Instant beforeAt, UUID beforeId, int limit);

	long countUnread(UUID recipientId);

	boolean markRead(UUID id, UUID recipientId);

	int markAllRead(UUID recipientId);
}
