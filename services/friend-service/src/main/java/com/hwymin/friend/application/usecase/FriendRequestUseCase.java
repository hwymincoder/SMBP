package com.hwymin.friend.application.usecase;

import com.hwymin.friend.application.exception.ServiceException;
import com.hwymin.friend.domain.entity.FriendRequest;
import com.hwymin.friend.domain.entity.Friendship;
import com.hwymin.friend.domain.entity.RequestStatus;
import com.hwymin.friend.domain.event.FriendRequestCreatedPayload;
import com.hwymin.friend.domain.event.FriendshipCreatedPayload;
import com.hwymin.friend.domain.repository.FriendRequestRepository;
import com.hwymin.friend.domain.repository.FriendshipRepository;
import com.hwymin.friend.domain.repository.UserBlockRepository;
import com.hwymin.messaging.outbox.OutboxRecorder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class FriendRequestUseCase {

	public enum Direction {
		INCOMING, OUTGOING
	}

	private final FriendRequestRepository requests;
	private final FriendshipRepository friendships;
	private final UserBlockRepository blocks;
	private final OutboxRecorder outbox;

	public FriendRequestUseCase(FriendRequestRepository requests, FriendshipRepository friendships,
			UserBlockRepository blocks, OutboxRecorder outbox) {
		this.requests = requests;
		this.friendships = friendships;
		this.blocks = blocks;
		this.outbox = outbox;
	}

	@Transactional
	public FriendRequest send(UUID requesterId, UUID addresseeId) {
		if (addresseeId == null) {
			throw ServiceException.badRequest("toUserId is required");
		}
		if (requesterId.equals(addresseeId)) {
			throw ServiceException.badRequest("cannot send a friend request to yourself");
		}
		if (blocks.existsBetween(requesterId, addresseeId)) {
			throw new ServiceException(409, "USER_BLOCKED", "one of the two users has blocked the other");
		}
		if (friendships.existsByUserIdAndFriendId(requesterId, addresseeId)) {
			throw new ServiceException(409, "ALREADY_FRIENDS", "the two users are already friends");
		}
		if (requests.existsPendingBetween(requesterId, addresseeId)) {
			throw new ServiceException(409, "REQUEST_ALREADY_PENDING", "a pending request already exists");
		}
		FriendRequest request = requests.save(new FriendRequest(requesterId, addresseeId));
		outbox.record("friend_request", request.getId().toString(), FriendEvents.REQUEST_CREATED, addresseeId.toString(),
				new FriendRequestCreatedPayload(request.getId(), requesterId, addresseeId, request.getCreatedAt()));
		return request;
	}

	@Transactional
	public Friendship accept(UUID requestId, UUID byUserId) {
		FriendRequest request = pendingFor(requestId, byUserId, request1 -> request1.getAddresseeId());
		if (blocks.existsBetween(request.getRequesterId(), request.getAddresseeId())) {
			throw new ServiceException(409, "USER_BLOCKED", "one of the two users has blocked the other");
		}
		request.respond(RequestStatus.ACCEPTED);
		Friendship friendship = friendships.save(new Friendship(request.getRequesterId(), request.getAddresseeId(), requestId));
		friendships.save(new Friendship(request.getAddresseeId(), request.getRequesterId(), requestId));
		outbox.record("friendship", friendship.getId().toString(), FriendEvents.FRIENDSHIP_CREATED,
				request.getRequesterId().toString(),
				new FriendshipCreatedPayload(friendship.getId(), request.getRequesterId(), request.getAddresseeId(),
						byUserId, friendship.getCreatedAt()));
		return friendship;
	}

	@Transactional
	public void decline(UUID requestId, UUID byUserId) {
		pendingFor(requestId, byUserId, FriendRequest::getAddresseeId).respond(RequestStatus.DECLINED);
	}

	@Transactional
	public void cancel(UUID requestId, UUID byUserId) {
		pendingFor(requestId, byUserId, FriendRequest::getRequesterId).respond(RequestStatus.CANCELED);
	}

	private FriendRequest pendingFor(UUID requestId, UUID userId,
			java.util.function.Function<FriendRequest, UUID> allowedActor) {
		FriendRequest request = requests.findById(requestId)
				.orElseThrow(() -> new ServiceException(404, "REQUEST_NOT_FOUND", "friend request not found"));
		if (!allowedActor.apply(request).equals(userId)) {
			throw new ServiceException(403, "NOT_ALLOWED", "you cannot act on this friend request");
		}
		if (!request.isPending()) {
			throw new ServiceException(409, "REQUEST_ALREADY_HANDLED", "friend request has already been handled");
		}
		return request;
	}

	@Transactional(readOnly = true)
	public Page<FriendRequest> pending(UUID userId, Direction direction, String cursor, int limit) {
		List<FriendRequest> rows;
		PageCursor after = cursor == null ? null : PageCursor.decode(cursor);
		if (direction == Direction.INCOMING) {
			rows = after == null ? requests.findIncomingFirst(userId, limit + 1)
					: requests.findIncomingAfter(userId, after.at(), after.id(), limit + 1);
		}
		else {
			rows = after == null ? requests.findOutgoingFirst(userId, limit + 1)
					: requests.findOutgoingAfter(userId, after.at(), after.id(), limit + 1);
		}
		boolean hasMore = rows.size() > limit;
		List<FriendRequest> items = hasMore ? rows.subList(0, limit) : rows;
		String next = hasMore ? new PageCursor(items.getLast().getCreatedAt(), items.getLast().getId()).encode() : null;
		return new Page<>(items, next);
	}
}
