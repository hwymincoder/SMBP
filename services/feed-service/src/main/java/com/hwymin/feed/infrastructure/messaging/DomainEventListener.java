package com.hwymin.feed.infrastructure.messaging;

import com.hwymin.feed.application.usecase.EngagementUseCase;
import com.hwymin.feed.application.usecase.PostChangedUseCase;
import com.hwymin.feed.application.usecase.RelationshipChangedUseCase;
import com.hwymin.feed.infrastructure.messaging.dto.BlockChanged;
import com.hwymin.feed.infrastructure.messaging.dto.CommentCreated;
import com.hwymin.feed.infrastructure.messaging.dto.FriendshipChanged;
import com.hwymin.feed.infrastructure.messaging.dto.PostChanged;
import com.hwymin.feed.infrastructure.messaging.dto.ReactionChanged;
import com.hwymin.messaging.event.EventCodec;
import com.hwymin.messaging.event.EventEnvelope;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
class DomainEventListener {

	private static final String GROUP = "feed-service";

	private final EventCodec codec;
	private final PostChangedUseCase posts;
	private final RelationshipChangedUseCase relationships;
	private final EngagementUseCase engagement;

	DomainEventListener(EventCodec codec, PostChangedUseCase posts, RelationshipChangedUseCase relationships,
			EngagementUseCase engagement) {
		this.codec = codec;
		this.posts = posts;
		this.relationships = relationships;
		this.engagement = engagement;
	}

	@KafkaListener(topics = "post.post.updated.v1", groupId = GROUP)
	void onPostUpdated(String message) {
		PostChanged event = codec.payloadAs(codec.fromJson(message), PostChanged.class);
		posts.onUpdated(event.postId(), event.authorId(), event.visibility(), event.createdAt());
	}

	@KafkaListener(topics = "post.post.deleted.v1", groupId = GROUP)
	void onPostDeleted(String message) {
		posts.onDeleted(codec.payloadAs(codec.fromJson(message), PostChanged.class).postId());
	}

	@KafkaListener(topics = "friend.friendship.created.v1", groupId = GROUP)
	void onFriendshipCreated(String message) {
		FriendshipChanged event = codec.payloadAs(codec.fromJson(message), FriendshipChanged.class);
		relationships.onFriendshipCreated(event.userId(), event.friendId());
	}

	@KafkaListener(topics = "friend.friendship.removed.v1", groupId = GROUP)
	void onFriendshipRemoved(String message) {
		FriendshipChanged event = codec.payloadAs(codec.fromJson(message), FriendshipChanged.class);
		relationships.onFriendshipRemoved(event.userId(), event.friendId());
	}

	@KafkaListener(topics = "friend.user.blocked.v1", groupId = GROUP)
	void onBlocked(String message) {
		BlockChanged event = codec.payloadAs(codec.fromJson(message), BlockChanged.class);
		relationships.onBlocked(event.blockerId(), event.blockedId());
	}

	@KafkaListener(topics = "friend.user.unblocked.v1", groupId = GROUP)
	void onUnblocked(String message) {
		BlockChanged event = codec.payloadAs(codec.fromJson(message), BlockChanged.class);
		relationships.onUnblocked(event.blockerId(), event.blockedId());
	}

	@KafkaListener(topics = "interaction.reaction.created.v1", groupId = GROUP)
	void onReactionCreated(String message) {
		onReaction(message, true);
	}

	@KafkaListener(topics = "interaction.reaction.removed.v1", groupId = GROUP)
	void onReactionRemoved(String message) {
		onReaction(message, false);
	}

	private void onReaction(String message, boolean added) {
		EventEnvelope envelope = codec.fromJson(message);
		ReactionChanged event = codec.payloadAs(envelope, ReactionChanged.class);
		if ("POST".equals(event.targetType())) {
			engagement.onReaction(envelope.eventId(), event.targetId(), added);
		}
	}

	@KafkaListener(topics = "comment.comment.created.v1", groupId = GROUP)
	void onCommentCreated(String message) {
		EventEnvelope envelope = codec.fromJson(message);
		engagement.onComment(envelope.eventId(), codec.payloadAs(envelope, CommentCreated.class).postId());
	}
}
