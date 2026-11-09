package com.hwymin.feed.application.usecase;

import com.hwymin.feed.domain.ranking.Decay;
import com.hwymin.feed.domain.ranking.EngagementBait;
import com.hwymin.feed.domain.ranking.PostFormat;
import com.hwymin.feed.domain.repository.RankingSignalStore;
import com.hwymin.messaging.inbox.InboxGuard;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class RankingSignalsUseCase {

	static final double REACTION_AFFINITY = 1.0;
	static final double EXPRESSIVE_REACTION_AFFINITY = 1.5;
	static final double COMMENT_REACTION_AFFINITY = 0.5;
	static final double COMMENT_AFFINITY = 3.0;
	static final double REPLY_AFFINITY = 2.0;
	static final double MENTION_AFFINITY = 1.0;
	static final double COMMENT_VELOCITY = 3.0;

	public record PostEvent(UUID eventId, UUID postId, UUID authorId, String visibility, Instant createdAt,
			String content, Integer mediaCount) {
	}

	public record ReactionEvent(UUID eventId, UUID userId, String targetType, UUID targetId, UUID targetOwnerId,
			String reactionType, boolean added, Instant occurredAt) {
	}

	public record CommentEvent(UUID eventId, UUID postId, UUID authorId, UUID postAuthorId, UUID parentAuthorId,
			List<UUID> mentionedUserIds, Instant occurredAt) {
	}

	private final InboxGuard inbox;
	private final RankingSignalStore signals;

	public RankingSignalsUseCase(InboxGuard inbox, RankingSignalStore signals) {
		this.inbox = inbox;
		this.signals = signals;
	}

	@Transactional
	public void onPostChanged(PostEvent event) {
		if (!inbox.firstTime(event.eventId(), "feed.ranking.post")) {
			return;
		}
		signals.upsertPost(meta(event));
	}

	@Transactional
	public void onPostDeleted(UUID eventId, UUID postId) {
		if (inbox.firstTime(eventId, "feed.ranking.post-deleted")) {
			signals.deletePost(postId);
		}
	}

	@Transactional
	public void onReaction(ReactionEvent event) {
		if (!inbox.firstTime(event.eventId(), event.added() ? "feed.ranking.reaction" : "feed.ranking.unreaction")) {
			return;
		}
		boolean self = event.userId().equals(event.targetOwnerId());
		Instant now = Instant.now();
		Instant at = at(event.occurredAt(), now);
		if (!"POST".equals(event.targetType())) {
			if (event.added() && !self) {
				signals.addAffinity(event.userId(), event.targetOwnerId(), affinity(COMMENT_REACTION_AFFINITY, at, now));
			}
			return;
		}
		int delta = event.added() ? 1 : -1;
		signals.addReaction(event.targetId(), event.targetOwnerId(), delta,
				Decay.weight(delta, at, now, Decay.VELOCITY_HALF_LIFE), at);
		signals.markEngager(event.targetId(), event.userId(), event.added(), 0, at);
		if (!event.added()) {
			signals.clearLabel(event.userId(), event.targetId(), RankingSignalStore.Label.REACTED);
			return;
		}
		signals.label(event.userId(), event.targetId(), RankingSignalStore.Label.REACTED);
		if (!self) {
			signals.addAffinity(event.userId(), event.targetOwnerId(), affinity(
					"LIKE".equals(event.reactionType()) ? REACTION_AFFINITY : EXPRESSIVE_REACTION_AFFINITY, at, now));
			signals.addFormatEngagement(event.userId(), event.targetId());
		}
	}

	@Transactional
	public void onComment(CommentEvent event) {
		if (!inbox.firstTime(event.eventId(), "feed.ranking.comment")) {
			return;
		}
		Instant now = Instant.now();
		Instant at = at(event.occurredAt(), now);
		signals.addComment(event.postId(), event.postAuthorId(), 1,
				Decay.weight(COMMENT_VELOCITY, at, now, Decay.VELOCITY_HALF_LIFE), at);
		signals.markEngager(event.postId(), event.authorId(), null, 1, at);
		signals.label(event.authorId(), event.postId(), RankingSignalStore.Label.COMMENTED);
		affinity(event.authorId(), event.postAuthorId(), affinity(COMMENT_AFFINITY, at, now));
		affinity(event.authorId(), event.parentAuthorId(), affinity(REPLY_AFFINITY, at, now));
		if (event.mentionedUserIds() != null) {
			event.mentionedUserIds().forEach(id -> affinity(event.authorId(), id, affinity(MENTION_AFFINITY, at, now)));
		}
		if (!event.authorId().equals(event.postAuthorId())) {
			signals.addFormatEngagement(event.authorId(), event.postId());
		}
	}

	@Transactional
	public void onCommentDeleted(UUID eventId, UUID postId, UUID authorId, UUID postAuthorId, Instant occurredAt) {
		if (!inbox.firstTime(eventId, "feed.ranking.comment-deleted")) {
			return;
		}
		Instant now = Instant.now();
		Instant at = at(occurredAt, now);
		signals.addComment(postId, postAuthorId, -1, Decay.weight(-COMMENT_VELOCITY, at, now, Decay.VELOCITY_HALF_LIFE),
				at);
		signals.markEngager(postId, authorId, null, -1, at);
	}

	private static Instant at(Instant occurredAt, Instant now) {
		return occurredAt == null || occurredAt.isAfter(now) ? now : occurredAt;
	}

	private static double affinity(double weight, Instant at, Instant now) {
		return Decay.weight(weight, at, now, Decay.AFFINITY_HALF_LIFE);
	}

	private void affinity(UUID viewerId, UUID authorId, double weight) {
		if (authorId != null && !authorId.equals(viewerId)) {
			signals.addAffinity(viewerId, authorId, weight);
		}
	}

	static RankingSignalStore.PostMeta meta(PostEvent event) {
		Integer contentLength = event.content() == null ? null : event.content().length();
		Boolean bait = event.content() == null ? null : EngagementBait.detect(event.content());
		String format = event.mediaCount() == null ? null : PostFormat.of(event.mediaCount()).name();
		return new RankingSignalStore.PostMeta(event.postId(), event.authorId(), event.visibility(), event.createdAt(),
				event.mediaCount(), contentLength, format, bait);
	}
}
