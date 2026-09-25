package com.hwymin.feed.application.usecase;

import com.hwymin.feed.application.command.FanOutPostCreatedCommand;
import com.hwymin.feed.domain.entity.FeedEntry;
import com.hwymin.feed.domain.repository.FeedEntryRepository;
import com.hwymin.feed.domain.repository.FollowerRepository;
import com.hwymin.messaging.inbox.InboxGuard;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class FanOutPostCreatedUseCase {

	/** Tên handler, cùng với eventId tạo thành PK của consumed_event: mỗi handler xử lý mỗi event đúng một lần. */
	static final String CONSUMER = "feed.fan-out.post-created";

	private final InboxGuard inbox;
	private final FollowerRepository followers;
	private final FeedEntryRepository feedEntries;

	public FanOutPostCreatedUseCase(InboxGuard inbox, FollowerRepository followers, FeedEntryRepository feedEntries) {
		this.inbox = inbox;
		this.followers = followers;
		this.feedEntries = feedEntries;
	}

	// Cả việc ghi consumed_event lẫn việc chèn feed_entry nằm trong transaction này: cùng commit hoặc cùng rollback.
	// Nếu tách ra, chèn consumed_event xong mà chèn feed_entry lỗi thì lần giao lại bị coi là "đã xử lý" và mất event.
	@Transactional
	public void fanOut(FanOutPostCreatedCommand command) {
		if (!inbox.firstTime(command.eventId(), CONSUMER)) {
			return;
		}

		// Danh sách người theo dõi lấy từ bảng follower của CHÍNH feeddb, không gọi sang post-service hay user-service.
		List<UUID> followerIds = followers.findFollowerIds(command.authorId());
		feedEntries.saveAll(followerIds.stream()
				.map(userId -> new FeedEntry(userId, command.postId(), command.authorId(), command.createdAt()))
				.toList());
	}
}
