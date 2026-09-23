package com.hwymin.friend.application.usecase;

import com.hwymin.friend.domain.entity.Friendship;
import com.hwymin.friend.domain.event.FriendshipCreatedPayload;
import com.hwymin.friend.domain.repository.FriendshipRepository;
import com.hwymin.messaging.outbox.OutboxRecorder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class CreateFriendshipUseCase {

	/** Tên event = tên topic. Đổi payload theo cách phá vỡ consumer thì tạo .v2, đừng sửa .v1. */
	static final String FRIENDSHIP_CREATED = "friend.friendship.created.v1";

	private final FriendshipRepository friendships;
	private final OutboxRecorder outbox;

	public CreateFriendshipUseCase(FriendshipRepository friendships, OutboxRecorder outbox) {
		this.friendships = friendships;
		this.outbox = outbox;
	}

	// Ghi friendship và dòng outbox trong CÙNG một transaction: cả hai cùng commit hoặc cùng rollback.
	// Không gọi Kafka ở đây; việc gửi là của OutboxPublisher, chạy sau khi transaction này đã commit.
	@Transactional
	public UUID create(UUID userId, UUID friendId) {
		Friendship friendship = friendships.save(new Friendship(userId, friendId));
		outbox.record("friendship", friendship.getId().toString(), FRIENDSHIP_CREATED,
				// Khoá partition = userId (người thực hiện kết bạn), không phải id friendship. Kafka chỉ đảm bảo thứ
				// tự TRONG một partition; các sự kiện kết bạn của cùng một user tới workflow-orchestrator đúng thứ tự
				// tạo, trong khi user khác nhau vẫn được xử lý song song.
				userId.toString(),
				new FriendshipCreatedPayload(friendship.getId(), userId, friendId, friendship.getCreatedAt()));
		return friendship.getId();
	}
}
