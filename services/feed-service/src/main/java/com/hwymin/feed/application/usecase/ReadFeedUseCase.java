package com.hwymin.feed.application.usecase;

import com.hwymin.feed.domain.port.FeedCache;
import com.hwymin.feed.domain.repository.FeedEntryStore;
import com.hwymin.feed.domain.repository.SystemFeedStore;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class ReadFeedUseCase {

	private static final String NEW_USER = "NEW";
	private static final String SYSTEM = "SYSTEM";

	private final FeedEntryStore feedEntries;
	private final SystemFeedStore systemFeed;
	private final FeedHydrator hydrator;
	private final FeedCache cache;
	private final ObjectMapper mapper;

	public ReadFeedUseCase(FeedEntryStore feedEntries, SystemFeedStore systemFeed, FeedHydrator hydrator,
			FeedCache cache, ObjectMapper mapper) {
		this.feedEntries = feedEntries;
		this.systemFeed = systemFeed;
		this.hydrator = hydrator;
		this.cache = cache;
		this.mapper = mapper;
	}

	public FeedPage read(UUID userId, String userType, String cursor, int limit) {
		boolean system = NEW_USER.equals(userType);
		String field = (system ? "system:" : "friends:") + limit;
		if (cursor == null) {
			Optional<String> cached = cache.get(userId, field);
			if (cached.isPresent()) {
				return mapper.readValue(cached.get(), FeedPage.class);
			}
		}
		FeedPage page = system ? systemPage(userId, cursor, limit) : friendsPage(userId, cursor, limit);
		if (cursor == null) {
			cache.put(userId, field, mapper.writeValueAsString(page));
		}
		return page;
	}

	private FeedPage friendsPage(UUID userId, String cursor, int limit) {
		FeedCursor after = cursor == null ? null : FeedCursor.decode(cursor);
		List<FeedEntryStore.Entry> rows = feedEntries.page(userId, after == null ? null : after.rank(),
				after == null ? null : after.postId(), limit + 1);
		boolean hasMore = rows.size() > limit;
		List<FeedEntryStore.Entry> entries = hasMore ? rows.subList(0, limit) : rows;
		String next = null;
		if (hasMore) {
			FeedEntryStore.Entry last = entries.getLast();
			next = new FeedCursor(last.rankKey(), last.postCreatedAt(), last.postId()).encode();
		}
		return new FeedPage(hydrator.hydrate(
				entries.stream().map(e -> new FeedHydrator.Row(e.postId(), e.sourceType())).toList(), userId), next);
	}

	private FeedPage systemPage(UUID userId, String cursor, int limit) {
		FeedCursor after = cursor == null ? null : FeedCursor.decode(cursor);
		List<SystemFeedStore.SystemEntry> rows = systemFeed.page(after == null ? null : after.rank(),
				after == null ? null : after.createdAt(), after == null ? null : after.postId(), limit + 1);
		boolean hasMore = rows.size() > limit;
		List<SystemFeedStore.SystemEntry> entries = hasMore ? rows.subList(0, limit) : rows;
		String next = null;
		if (hasMore) {
			SystemFeedStore.SystemEntry last = entries.getLast();
			next = new FeedCursor(last.score(), last.postCreatedAt(), last.postId()).encode();
		}
		return new FeedPage(hydrator.hydrate(
				entries.stream().map(e -> new FeedHydrator.Row(e.postId(), SYSTEM)).toList(), userId), next);
	}
}
