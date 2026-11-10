package com.hwymin.notification.infrastructure.messaging;

import com.hwymin.messaging.event.EventCodec;
import com.hwymin.messaging.event.EventEnvelope;
import com.hwymin.notification.application.usecase.RecordNotificationsUseCase;
import com.hwymin.notification.domain.model.NotificationDraft;
import com.hwymin.notification.domain.model.NotificationType;
import com.hwymin.notification.domain.model.SubjectType;
import com.hwymin.notification.domain.port.FriendDirectory;
import com.hwymin.notification.infrastructure.messaging.dto.CommentCreated;
import com.hwymin.notification.infrastructure.messaging.dto.FriendRequestCreated;
import com.hwymin.notification.infrastructure.messaging.dto.FriendshipCreated;
import com.hwymin.notification.infrastructure.messaging.dto.PostCreated;
import com.hwymin.notification.infrastructure.messaging.dto.ReactionCreated;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Component
class DomainEventListener {

	private static final String GROUP = "notification-service";

	private final EventCodec codec;
	private final RecordNotificationsUseCase notifications;
	private final FriendDirectory friends;

	DomainEventListener(EventCodec codec, RecordNotificationsUseCase notifications, FriendDirectory friends) {
		this.codec = codec;
		this.notifications = notifications;
		this.friends = friends;
	}

	@KafkaListener(topics = "post.post.created.v1", groupId = GROUP)
	void onPostCreated(String message) {
		EventEnvelope envelope = codec.fromJson(message);
		PostCreated event = codec.payloadAs(envelope, PostCreated.class);
		if ("PRIVATE".equals(event.visibility())) {
			return;
		}
		List<NotificationDraft> drafts = friends.friendIds(event.authorId()).stream()
				.map(friend -> new NotificationDraft(friend, event.authorId(), NotificationType.POST_CREATED,
						SubjectType.POST, event.postId()))
				.toList();
		notifications.record(envelope.eventId(), "notification.post-created", envelope.occurredAt(), drafts);
	}

	@KafkaListener(topics = "comment.comment.created.v1", groupId = GROUP)
	void onCommentCreated(String message) {
		EventEnvelope envelope = codec.fromJson(message);
		CommentCreated event = codec.payloadAs(envelope, CommentCreated.class);
		List<NotificationDraft> drafts = new ArrayList<>();
		UUID actor = event.authorId();
		if (event.postAuthorId() != null && !event.postAuthorId().equals(event.parentAuthorId())) {
			drafts.add(new NotificationDraft(event.postAuthorId(), actor, NotificationType.COMMENT_CREATED,
					SubjectType.POST, event.postId()));
		}
		if (event.parentAuthorId() != null) {
			drafts.add(new NotificationDraft(event.parentAuthorId(), actor, NotificationType.COMMENT_REPLIED,
					SubjectType.COMMENT, event.parentId()));
		}
		if (event.mentionedUserIds() != null) {
			event.mentionedUserIds().forEach(mentioned -> drafts.add(new NotificationDraft(mentioned, actor,
					NotificationType.COMMENT_MENTIONED, SubjectType.COMMENT, event.commentId())));
		}
		notifications.record(envelope.eventId(), "notification.comment-created", envelope.occurredAt(), drafts);
	}

	@KafkaListener(topics = "interaction.reaction.created.v1", groupId = GROUP)
	void onReactionCreated(String message) {
		EventEnvelope envelope = codec.fromJson(message);
		ReactionCreated event = codec.payloadAs(envelope, ReactionCreated.class);
		notifications.record(envelope.eventId(), "notification.reaction-created", envelope.occurredAt(),
				List.of(new NotificationDraft(event.targetOwnerId(), event.userId(), NotificationType.REACTION_CREATED,
						SubjectType.valueOf(event.targetType()), event.targetId())));
	}

	@KafkaListener(topics = "friend.request.created.v1", groupId = GROUP)
	void onFriendRequested(String message) {
		EventEnvelope envelope = codec.fromJson(message);
		FriendRequestCreated event = codec.payloadAs(envelope, FriendRequestCreated.class);
		notifications.record(envelope.eventId(), "notification.friend-requested", envelope.occurredAt(),
				List.of(new NotificationDraft(event.toUserId(), event.fromUserId(), NotificationType.FRIEND_REQUESTED,
						SubjectType.USER, event.fromUserId())));
	}

	@KafkaListener(topics = "friend.friendship.created.v1", groupId = GROUP)
	void onFriendshipCreated(String message) {
		EventEnvelope envelope = codec.fromJson(message);
		FriendshipCreated event = codec.payloadAs(envelope, FriendshipCreated.class);
		if (event.acceptedBy() == null) {
			return;
		}
		UUID requester = event.acceptedBy().equals(event.userId()) ? event.friendId() : event.userId();
		notifications.record(envelope.eventId(), "notification.friend-accepted", envelope.occurredAt(),
				List.of(new NotificationDraft(requester, event.acceptedBy(), NotificationType.FRIEND_ACCEPTED,
						SubjectType.USER, event.acceptedBy())));
	}
}
