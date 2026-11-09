package com.hwymin.feed.application.usecase;

import com.hwymin.feed.application.exception.FeedPostNotFoundException;
import com.hwymin.feed.application.exception.OwnContentFeedbackException;
import com.hwymin.feed.domain.repository.FeedbackStore;
import com.hwymin.feed.domain.repository.RankingSignalStore;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Service
public class FeedFeedbackUseCase {

	public static final Duration SNOOZE = Duration.ofDays(30);
	static final double HIDE_NEGATIVE = 1.0;
	static final double REPORT_NEGATIVE = 2.0;
	static final double SNOOZE_NEGATIVE = 2.0;

	private final FeedbackStore feedback;
	private final RankingSignalStore signals;

	public FeedFeedbackUseCase(FeedbackStore feedback, RankingSignalStore signals) {
		this.feedback = feedback;
		this.signals = signals;
	}

	@Transactional
	public void hide(UUID viewerId, UUID postId) {
		UUID authorId = authorOf(viewerId, postId);
		if (feedback.add(viewerId, postId, FeedbackStore.Type.HIDE)) {
			signals.addFeedbackCounts(postId, 1, 0);
			signals.addNegative(viewerId, authorId, HIDE_NEGATIVE);
			signals.label(viewerId, postId, RankingSignalStore.Label.HIDDEN);
		}
	}

	@Transactional
	public void unhide(UUID viewerId, UUID postId) {
		UUID authorId = authorOf(viewerId, postId);
		if (feedback.remove(viewerId, postId, FeedbackStore.Type.HIDE)) {
			signals.addFeedbackCounts(postId, -1, 0);
			signals.addNegative(viewerId, authorId, -HIDE_NEGATIVE);
			signals.clearLabel(viewerId, postId, RankingSignalStore.Label.HIDDEN);
		}
	}

	@Transactional
	public void report(UUID viewerId, UUID postId) {
		UUID authorId = authorOf(viewerId, postId);
		if (feedback.add(viewerId, postId, FeedbackStore.Type.REPORT)) {
			signals.addFeedbackCounts(postId, 0, 1);
			signals.addNegative(viewerId, authorId, REPORT_NEGATIVE);
		}
		hide(viewerId, postId);
	}

	@Transactional
	public Instant snooze(UUID viewerId, UUID authorId) {
		if (authorId.equals(viewerId)) {
			throw new OwnContentFeedbackException();
		}
		Instant until = Instant.now().plus(SNOOZE);
		feedback.snooze(viewerId, authorId, until);
		signals.addNegative(viewerId, authorId, SNOOZE_NEGATIVE);
		return until;
	}

	@Transactional
	public void unsnooze(UUID viewerId, UUID authorId) {
		if (feedback.unsnooze(viewerId, authorId)) {
			signals.addNegative(viewerId, authorId, -SNOOZE_NEGATIVE);
		}
	}

	private UUID authorOf(UUID viewerId, UUID postId) {
		UUID authorId = feedback.authorOf(viewerId, postId).orElseThrow(FeedPostNotFoundException::new);
		if (authorId.equals(viewerId)) {
			throw new OwnContentFeedbackException();
		}
		return authorId;
	}
}
