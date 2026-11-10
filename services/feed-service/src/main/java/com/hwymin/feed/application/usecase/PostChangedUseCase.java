package com.hwymin.feed.application.usecase;

import com.hwymin.feed.domain.repository.FeedEntryStore;
import com.hwymin.feed.domain.repository.FollowerRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
public class PostChangedUseCase {

	private final FeedEntryStore feedEntries;
	private final FollowerRepository followers;

	public PostChangedUseCase(FeedEntryStore feedEntries, FollowerRepository followers) {
		this.feedEntries = feedEntries;
		this.followers = followers;
	}

	@Transactional
	public void onDeleted(UUID postId) {
		feedEntries.deleteByPost(postId);
	}

	@Transactional
	public void onUpdated(UUID postId, UUID authorId, String visibility, Instant createdAt) {
		if ("PRIVATE".equals(visibility)) {
			feedEntries.deleteByPostExceptAuthor(postId, authorId);
			return;
		}
		feedEntries.insertRealtime(followers.findFollowerIds(authorId), postId, authorId, createdAt);
	}
}
