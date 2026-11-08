package com.hwymin.notification.application.usecase;

import com.hwymin.notification.application.exception.ServiceException;
import com.hwymin.notification.domain.model.Notification;
import com.hwymin.notification.domain.repository.NotificationRepository;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.UUID;

@Service
public class ReadNotificationsUseCase {

	public record NotificationPage(List<Notification> items, String nextCursor) {
	}

	private final NotificationRepository notifications;

	public ReadNotificationsUseCase(NotificationRepository notifications) {
		this.notifications = notifications;
	}

	public NotificationPage list(UUID recipientId, String cursor, int limit) {
		Instant beforeAt = null;
		UUID beforeId = null;
		if (cursor != null) {
			try {
				String raw = new String(Base64.getUrlDecoder().decode(cursor), StandardCharsets.UTF_8);
				int separator = raw.indexOf('|');
				beforeAt = Instant.parse(raw.substring(0, separator));
				beforeId = UUID.fromString(raw.substring(separator + 1));
			}
			catch (RuntimeException ex) {
				throw new ServiceException(400, "INVALID_CURSOR", "cursor is invalid");
			}
		}
		List<Notification> rows = notifications.findPage(recipientId, beforeAt, beforeId, limit + 1);
		boolean hasMore = rows.size() > limit;
		List<Notification> items = hasMore ? rows.subList(0, limit) : rows;
		String next = null;
		if (hasMore) {
			Notification last = items.getLast();
			next = Base64.getUrlEncoder().withoutPadding()
					.encodeToString((last.updatedAt() + "|" + last.id()).getBytes(StandardCharsets.UTF_8));
		}
		return new NotificationPage(items, next);
	}

	public long countUnread(UUID recipientId) {
		return notifications.countUnread(recipientId);
	}

	public void markRead(UUID id, UUID recipientId) {
		if (!notifications.markRead(id, recipientId)) {
			throw new ServiceException(404, "NOTIFICATION_NOT_FOUND", "notification not found");
		}
	}

	public int markAllRead(UUID recipientId) {
		return notifications.markAllRead(recipientId);
	}
}
