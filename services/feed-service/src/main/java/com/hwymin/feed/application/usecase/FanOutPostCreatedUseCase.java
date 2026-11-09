package com.hwymin.feed.application.usecase;

import com.hwymin.feed.application.command.FanOutPostCreatedCommand;
import com.hwymin.feed.domain.repository.FeedEntryStore;
import com.hwymin.feed.domain.repository.FollowerRepository;
import com.hwymin.messaging.inbox.InboxGuard;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FanOutPostCreatedUseCase {

	static final String CONSUMER = "feed.fan-out.post-created";
	static final String SELF = "SELF";

	private final InboxGuard inbox;
	private final FollowerRepository followers;
	private final FeedEntryStore feedEntries;

	public FanOutPostCreatedUseCase(InboxGuard inbox, FollowerRepository followers, FeedEntryStore feedEntries) {
		this.inbox = inbox;
		this.followers = followers;
		this.feedEntries = feedEntries;
	}

	@Transactional
	public void fanOut(FanOutPostCreatedCommand command) {
		if (!inbox.firstTime(command.eventId(), CONSUMER)) {
			return;
		}
		feedEntries.insertRealtime(command.authorId(), command.postId(), command.authorId(), SELF, command.createdAt());
		if (!"PRIVATE".equals(command.visibility())) {
			feedEntries.insertRealtime(followers.findFollowerIds(command.authorId()), command.postId(),
					command.authorId(), command.createdAt());
		}
	}
}
