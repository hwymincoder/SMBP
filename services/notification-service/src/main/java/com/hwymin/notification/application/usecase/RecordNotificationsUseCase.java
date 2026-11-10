package com.hwymin.notification.application.usecase;

import com.hwymin.messaging.inbox.InboxGuard;
import com.hwymin.notification.domain.model.Notification;
import com.hwymin.notification.domain.model.NotificationDraft;
import com.hwymin.notification.domain.port.ActorDirectory;
import com.hwymin.notification.domain.port.NotificationPusher;
import com.hwymin.notification.domain.repository.NotificationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
public class RecordNotificationsUseCase {

	private static final long SECONDS_PER_HOUR = 3600;

	private final InboxGuard inbox;
	private final NotificationRepository notifications;
	private final ActorDirectory actors;
	private final NotificationPusher pusher;

	public RecordNotificationsUseCase(InboxGuard inbox, NotificationRepository notifications, ActorDirectory actors,
			NotificationPusher pusher) {
		this.inbox = inbox;
		this.notifications = notifications;
		this.actors = actors;
		this.pusher = pusher;
	}

	@Transactional
	public void record(UUID eventId, String consumer, Instant occurredAt, List<NotificationDraft> drafts) {
		if (!inbox.firstTime(eventId, consumer)) {
			return;
		}
		Map<UUID, Optional<ActorDirectory.Actor>> profiles = new HashMap<>();
		List<Notification> saved = new ArrayList<>();
		for (NotificationDraft draft : drafts) {
			if (draft.recipientId() == null || draft.recipientId().equals(draft.actorId())) {
				continue;
			}
			Optional<ActorDirectory.Actor> actor = profiles.computeIfAbsent(draft.actorId(), actors::find);
			saved.add(notifications.upsert(draft, groupKey(draft, occurredAt),
					actor.map(ActorDirectory.Actor::displayName).orElse(null),
					actor.map(ActorDirectory.Actor::avatarUrl).orElse(null)));
		}
		pushAfterCommit(saved);
	}

	private void pushAfterCommit(List<Notification> saved) {
		TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
			@Override
			public void afterCommit() {
				saved.forEach(pusher::push);
			}
		});
	}

	static String groupKey(NotificationDraft draft, Instant occurredAt) {
		return draft.recipientId() + ":" + draft.type() + ":" + draft.subjectId() + ":"
				+ occurredAt.getEpochSecond() / SECONDS_PER_HOUR;
	}
}
