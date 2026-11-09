package com.hwymin.feed.infrastructure.messaging;

import com.hwymin.feed.application.usecase.RankingSignalsUseCase;
import com.hwymin.feed.infrastructure.messaging.dto.CommentCreated;
import com.hwymin.feed.infrastructure.messaging.dto.CommentDeleted;
import com.hwymin.feed.infrastructure.messaging.dto.PostChanged;
import com.hwymin.feed.infrastructure.messaging.dto.PostCreated;
import com.hwymin.feed.infrastructure.messaging.dto.ReactionChanged;
import com.hwymin.messaging.event.EventCodec;
import com.hwymin.messaging.event.EventEnvelope;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
class RankingSignalListener {

	static final String GROUP = "feed-service-ranking";

	private final EventCodec codec;
	private final RankingSignalsUseCase signals;

	RankingSignalListener(EventCodec codec, RankingSignalsUseCase signals) {
		this.codec = codec;
		this.signals = signals;
	}

	@KafkaListener(topics = "post.post.created.v1", groupId = GROUP)
	void onPostCreated(String message) {
		EventEnvelope envelope = codec.fromJson(message);
		PostCreated post = codec.payloadAs(envelope, PostCreated.class);
		signals.onPostChanged(new RankingSignalsUseCase.PostEvent(envelope.eventId(), post.postId(), post.authorId(),
				post.visibility(), post.createdAt(), post.content(), post.mediaCount()));
	}

	@KafkaListener(topics = "post.post.updated.v1", groupId = GROUP)
	void onPostUpdated(String message) {
		EventEnvelope envelope = codec.fromJson(message);
		PostChanged post = codec.payloadAs(envelope, PostChanged.class);
		signals.onPostChanged(new RankingSignalsUseCase.PostEvent(envelope.eventId(), post.postId(), post.authorId(),
				post.visibility(), post.createdAt(), post.content(), post.mediaCount()));
	}

	@KafkaListener(topics = "post.post.deleted.v1", groupId = GROUP)
	void onPostDeleted(String message) {
		EventEnvelope envelope = codec.fromJson(message);
		signals.onPostDeleted(envelope.eventId(), codec.payloadAs(envelope, PostChanged.class).postId());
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
		ReactionChanged r = codec.payloadAs(envelope, ReactionChanged.class);
		signals.onReaction(new RankingSignalsUseCase.ReactionEvent(envelope.eventId(), r.userId(), r.targetType(),
				r.targetId(), r.targetOwnerId(), r.reactionType(), added,
				r.occurredAt() != null ? r.occurredAt() : envelope.occurredAt()));
	}

	@KafkaListener(topics = "comment.comment.created.v1", groupId = GROUP)
	void onCommentCreated(String message) {
		EventEnvelope envelope = codec.fromJson(message);
		CommentCreated c = codec.payloadAs(envelope, CommentCreated.class);
		signals.onComment(new RankingSignalsUseCase.CommentEvent(envelope.eventId(), c.postId(), c.authorId(),
				c.postAuthorId(), c.parentAuthorId(), c.mentionedUserIds(),
				c.createdAt() != null ? c.createdAt() : envelope.occurredAt()));
	}

	@KafkaListener(topics = "comment.comment.deleted.v1", groupId = GROUP)
	void onCommentDeleted(String message) {
		EventEnvelope envelope = codec.fromJson(message);
		CommentDeleted c = codec.payloadAs(envelope, CommentDeleted.class);
		signals.onCommentDeleted(envelope.eventId(), c.postId(), c.authorId(), c.postAuthorId(),
				c.deletedAt() != null ? c.deletedAt() : envelope.occurredAt());
	}
}
