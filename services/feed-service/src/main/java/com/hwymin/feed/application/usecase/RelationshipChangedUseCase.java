package com.hwymin.feed.application.usecase;

import com.hwymin.feed.domain.port.FeedCache;
import com.hwymin.feed.domain.repository.BackfillJobStore;
import com.hwymin.feed.domain.repository.FeedEntryStore;
import com.hwymin.feed.domain.repository.FollowerRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class RelationshipChangedUseCase {

	private final FollowerRepository followers;
	private final FeedEntryStore feedEntries;
	private final BackfillJobStore blocks;
	private final FeedCache cache;

	public RelationshipChangedUseCase(FollowerRepository followers, FeedEntryStore feedEntries, BackfillJobStore blocks,
			FeedCache cache) {
		this.followers = followers;
		this.feedEntries = feedEntries;
		this.blocks = blocks;
		this.cache = cache;
	}

	@Transactional
	public void onFriendshipCreated(UUID a, UUID b) {
		followers.addPair(a, b);
	}

	@Transactional
	public void onFriendshipRemoved(UUID a, UUID b) {
		followers.removePair(a, b);
		feedEntries.deleteBetween(a, b);
		cache.evict(List.of(a, b));
	}

	@Transactional
	public void onBlocked(UUID blockerId, UUID blockedId) {
		blocks.addBlock(blockerId, blockedId);
		onFriendshipRemoved(blockerId, blockedId);
	}

	@Transactional
	public void onUnblocked(UUID blockerId, UUID blockedId) {
		blocks.removeBlock(blockerId, blockedId);
	}
}
