package com.hwymin.feed.application.usecase;

import com.hwymin.feed.application.command.FanOutPostCreatedCommand;
import com.hwymin.feed.domain.port.FeedCache;
import com.hwymin.feed.domain.repository.FeedEntryStore;
import com.hwymin.feed.domain.repository.FollowerRepository;
import com.hwymin.feed.domain.repository.SystemFeedStore;
import com.hwymin.messaging.inbox.InboxGuard;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class FanOutPostCreatedUseCase {

	static final String CONSUMER = "feed.fan-out.post-created";
	static final String SELF = "SELF";

	private final InboxGuard inbox;
	private final FollowerRepository followers;
	private final FeedEntryStore feedEntries;
	private final SystemFeedStore systemFeed;
	private final FeedCache cache;

	public FanOutPostCreatedUseCase(InboxGuard inbox, FollowerRepository followers, FeedEntryStore feedEntries,
			SystemFeedStore systemFeed, FeedCache cache) {
		this.inbox = inbox;
		this.followers = followers;
		this.feedEntries = feedEntries;
		this.systemFeed = systemFeed;
		this.cache = cache;
	}

	@Transactional
	public void fanOut(FanOutPostCreatedCommand command) {
		if (!inbox.firstTime(command.eventId(), CONSUMER)) {
			return;
		}
		List<UUID> affected = new ArrayList<>();
		affected.add(command.authorId());
		feedEntries.insertRealtime(command.authorId(), command.postId(), command.authorId(), SELF, command.createdAt());
		if (!"PRIVATE".equals(command.visibility())) {
			List<UUID> followerIds = followers.findFollowerIds(command.authorId());
			feedEntries.insertRealtime(followerIds, command.postId(), command.authorId(), command.createdAt());
			affected.addAll(followerIds);
		}
		if (command.visibility() == null || "PUBLIC".equals(command.visibility())) {
			systemFeed.add(command.postId(), command.authorId(), command.createdAt());
		}
		cache.evict(affected);
	}
}
