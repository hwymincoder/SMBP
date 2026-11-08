package com.hwymin.feed.application.usecase;

import com.hwymin.feed.domain.port.FeedCache;
import com.hwymin.feed.domain.repository.FeedEntryStore;
import com.hwymin.feed.domain.repository.FollowerRepository;
import com.hwymin.feed.domain.repository.SystemFeedStore;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class PostChangedUseCase {

	private final FeedEntryStore feedEntries;
	private final SystemFeedStore systemFeed;
	private final FollowerRepository followers;
	private final FeedCache cache;

	public PostChangedUseCase(FeedEntryStore feedEntries, SystemFeedStore systemFeed, FollowerRepository followers,
			FeedCache cache) {
		this.feedEntries = feedEntries;
		this.systemFeed = systemFeed;
		this.followers = followers;
		this.cache = cache;
	}

	@Transactional
	public void onDeleted(UUID postId) {
		List<UUID> users = feedEntries.deleteByPost(postId);
		systemFeed.remove(postId);
		cache.evict(users);
	}

	@Transactional
	public void onUpdated(UUID postId, UUID authorId, String visibility, Instant createdAt) {
		if ("PRIVATE".equals(visibility)) {
			cache.evict(feedEntries.deleteByPostExceptAuthor(postId, authorId));
			systemFeed.remove(postId);
			return;
		}
		List<UUID> followerIds = followers.findFollowerIds(authorId);
		feedEntries.insertRealtime(followerIds, postId, authorId, createdAt);
		if ("PUBLIC".equals(visibility)) {
			systemFeed.add(postId, authorId, createdAt);
		}
		else {
			systemFeed.remove(postId);
		}
		cache.evict(followerIds);
	}
}
