package com.hwymin.friend.application.usecase;

import com.hwymin.friend.application.exception.ServiceException;
import com.hwymin.friend.domain.entity.UserBlock;
import com.hwymin.friend.domain.event.UserBlockChangedPayload;
import com.hwymin.friend.domain.repository.FriendRequestRepository;
import com.hwymin.friend.domain.repository.FriendshipRepository;
import com.hwymin.friend.domain.repository.UserBlockRepository;
import com.hwymin.messaging.outbox.OutboxRecorder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class BlockUseCase {

	private final UserBlockRepository blocks;
	private final FriendshipRepository friendships;
	private final FriendRequestRepository requests;
	private final FriendshipUseCase friendshipEvents;
	private final OutboxRecorder outbox;

	public BlockUseCase(UserBlockRepository blocks, FriendshipRepository friendships, FriendRequestRepository requests,
			FriendshipUseCase friendshipEvents, OutboxRecorder outbox) {
		this.blocks = blocks;
		this.friendships = friendships;
		this.requests = requests;
		this.friendshipEvents = friendshipEvents;
		this.outbox = outbox;
	}

	@Transactional(readOnly = true)
	public List<UserBlock> blockedBy(UUID userId) {
		return blocks.findByBlockerIdOrderByCreatedAtDesc(userId);
	}

	/** Who has blocked {@code userId}: user-service hides these people from that user's search and profile view. */
	@Transactional(readOnly = true)
	public List<UUID> blockerIdsOf(UUID userId) {
		return blocks.findBlockerIds(userId);
	}

	@Transactional
	public void block(UUID blockerId, UUID blockedId) {
		if (blockerId.equals(blockedId)) {
			throw ServiceException.badRequest("cannot block yourself");
		}
		if (blocks.existsByBlockerIdAndBlockedId(blockerId, blockedId)) {
			return;
		}
		blocks.save(new UserBlock(blockerId, blockedId));
		requests.cancelPendingBetween(blockerId, blockedId);
		if (friendships.deletePair(blockerId, blockedId) > 0) {
			friendshipEvents.recordRemoved(blockerId, blockedId);
		}
		outbox.record("user_block", blockerId + ":" + blockedId, FriendEvents.USER_BLOCKED, blockerId.toString(),
				new UserBlockChangedPayload(blockerId, blockedId, Instant.now()));
	}

	@Transactional
	public void unblock(UUID blockerId, UUID blockedId) {
		if (blocks.deleteBlock(blockerId, blockedId) > 0) {
			outbox.record("user_block", blockerId + ":" + blockedId, FriendEvents.USER_UNBLOCKED, blockerId.toString(),
					new UserBlockChangedPayload(blockerId, blockedId, Instant.now()));
		}
	}
}
