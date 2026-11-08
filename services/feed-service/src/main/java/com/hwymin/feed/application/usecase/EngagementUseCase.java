package com.hwymin.feed.application.usecase;

import com.hwymin.feed.domain.repository.SystemFeedStore;
import com.hwymin.messaging.inbox.InboxGuard;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class EngagementUseCase {

	static final int REACTION_WEIGHT = 1;
	static final int COMMENT_WEIGHT = 3;

	private final InboxGuard inbox;
	private final SystemFeedStore systemFeed;

	public EngagementUseCase(InboxGuard inbox, SystemFeedStore systemFeed) {
		this.inbox = inbox;
		this.systemFeed = systemFeed;
	}

	@Transactional
	public void onReaction(UUID eventId, UUID postId, boolean added) {
		if (inbox.firstTime(eventId, "feed.engagement.reaction")) {
			systemFeed.addEngagement(postId, added ? REACTION_WEIGHT : -REACTION_WEIGHT);
		}
	}

	@Transactional
	public void onComment(UUID eventId, UUID postId) {
		if (inbox.firstTime(eventId, "feed.engagement.comment")) {
			systemFeed.addEngagement(postId, COMMENT_WEIGHT);
		}
	}
}
