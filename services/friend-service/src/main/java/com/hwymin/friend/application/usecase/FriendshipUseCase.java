package com.hwymin.friend.application.usecase;

import com.hwymin.friend.application.exception.ServiceException;
import com.hwymin.friend.domain.entity.Friendship;
import com.hwymin.friend.domain.event.FriendshipRemovedPayload;
import com.hwymin.friend.domain.repository.FriendshipRepository;
import com.hwymin.friend.domain.repository.UserBlockRepository;
import com.hwymin.messaging.outbox.OutboxRecorder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class FriendshipUseCase {

	public record Relationship(boolean friends, boolean blocked) {
	}

	private final FriendshipRepository friendships;
	private final UserBlockRepository blocks;
	private final OutboxRecorder outbox;

	public FriendshipUseCase(FriendshipRepository friendships, UserBlockRepository blocks, OutboxRecorder outbox) {
		this.friendships = friendships;
		this.blocks = blocks;
		this.outbox = outbox;
	}

	@Transactional(readOnly = true)
	public Page<Friendship> list(UUID userId, UUID viewerId, String cursor, int limit) {
		if (blocks.existsBetween(userId, viewerId)) {
			return new Page<>(List.of(), null);
		}
		List<Friendship> rows;
		if (cursor == null) {
			rows = friendships.findPageFirst(userId, limit + 1);
		}
		else {
			PageCursor after = PageCursor.decode(cursor);
			rows = friendships.findPageAfter(userId, after.at(), after.id(), limit + 1);
		}
		boolean hasMore = rows.size() > limit;
		List<Friendship> items = hasMore ? rows.subList(0, limit) : rows;
		String next = hasMore ? new PageCursor(items.getLast().getCreatedAt(), items.getLast().getId()).encode() : null;
		return new Page<>(items, next);
	}

	@Transactional
	public void unfriend(UUID userId, UUID friendId) {
		if (friendships.deletePair(userId, friendId) == 0) {
			throw new ServiceException(404, "NOT_FRIENDS", "the two users are not friends");
		}
		recordRemoved(userId, friendId);
	}

	void recordRemoved(UUID userId, UUID friendId) {
		outbox.record("friendship", userId + ":" + friendId, FriendEvents.FRIENDSHIP_REMOVED, userId.toString(),
				new FriendshipRemovedPayload(userId, friendId, Instant.now()));
	}

	@Transactional(readOnly = true)
	public Relationship relationship(UUID userId, UUID otherId) {
		return new Relationship(friendships.existsByUserIdAndFriendId(userId, otherId),
				blocks.existsBetween(userId, otherId));
	}

	@Transactional(readOnly = true)
	public List<UUID> friendIds(UUID userId) {
		return friendships.findFriendIds(userId);
	}

	@Transactional(readOnly = true)
	public long mutualCount(UUID userId, UUID friendId) {
		return friendships.countMutual(userId, friendId);
	}
}
