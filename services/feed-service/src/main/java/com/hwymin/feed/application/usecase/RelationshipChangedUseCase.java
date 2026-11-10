package com.hwymin.feed.application.usecase;

import com.hwymin.feed.domain.repository.BackfillJobStore;
import com.hwymin.feed.domain.repository.FeedEntryStore;
import com.hwymin.feed.domain.repository.FollowerRepository;
import com.hwymin.feed.domain.repository.RankingSignalStore;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class RelationshipChangedUseCase {

	private final FollowerRepository followers;
	private final FeedEntryStore feedEntries;
	private final BackfillJobStore blocks;
	private final RankingSignalStore signals;

	public RelationshipChangedUseCase(FollowerRepository followers, FeedEntryStore feedEntries, BackfillJobStore blocks,
			RankingSignalStore signals) {
		this.followers = followers;
		this.feedEntries = feedEntries;
		this.blocks = blocks;
		this.signals = signals;
	}

	@Transactional
	public void onFriendshipCreated(UUID a, UUID b) {
		followers.addPair(a, b);
	}

	@Transactional
	public void onFriendshipRemoved(UUID a, UUID b) {
		followers.removePair(a, b);
		feedEntries.deleteBetween(a, b);
	}

	@Transactional
	public void onBlocked(UUID blockerId, UUID blockedId) {
		blocks.addBlock(blockerId, blockedId);
		onFriendshipRemoved(blockerId, blockedId);
		signals.deleteAffinityBetween(blockerId, blockedId);
	}

	@Transactional
	public void onUnblocked(UUID blockerId, UUID blockedId) {
		blocks.removeBlock(blockerId, blockedId);
	}
}
