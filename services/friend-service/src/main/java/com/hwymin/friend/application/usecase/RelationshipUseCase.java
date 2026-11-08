package com.hwymin.friend.application.usecase;

import com.hwymin.friend.domain.entity.FriendRequest;
import com.hwymin.friend.domain.entity.UserBlock;
import com.hwymin.friend.domain.repository.FriendRequestRepository;
import com.hwymin.friend.domain.repository.FriendshipRepository;
import com.hwymin.friend.domain.repository.UserBlockRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class RelationshipUseCase {

	public record View(UUID userId, String status, UUID requestId, boolean blockedByMe) {
	}

	private final FriendshipRepository friendships;
	private final FriendRequestRepository requests;
	private final UserBlockRepository blocks;

	public RelationshipUseCase(FriendshipRepository friendships, FriendRequestRepository requests,
			UserBlockRepository blocks) {
		this.friendships = friendships;
		this.requests = requests;
		this.blocks = blocks;
	}

	@Transactional(readOnly = true)
	public List<View> views(UUID viewerId, Collection<UUID> userIds) {
		if (userIds.isEmpty()) {
			return List.of();
		}
		Set<UUID> friends = new HashSet<>(friendships.findFriendIds(viewerId));
		Map<UUID, FriendRequest> pending = new HashMap<>();
		for (FriendRequest request : requests.findPendingWith(viewerId, userIds)) {
			UUID other = request.getRequesterId().equals(viewerId) ? request.getAddresseeId() : request.getRequesterId();
			pending.put(other, request);
		}
		Set<UUID> blockedByMe = new HashSet<>();
		Set<UUID> blockedEitherWay = new HashSet<>();
		for (UserBlock block : blocks.findInvolving(viewerId, userIds)) {
			if (block.getBlockerId().equals(viewerId)) {
				blockedByMe.add(block.getBlockedId());
				blockedEitherWay.add(block.getBlockedId());
			}
			else {
				blockedEitherWay.add(block.getBlockerId());
			}
		}
		return userIds.stream().distinct().map(userId -> {
			boolean mine = blockedByMe.contains(userId);
			if (userId.equals(viewerId)) {
				return new View(userId, "SELF", null, false);
			}
			if (blockedEitherWay.contains(userId)) {
				return new View(userId, "BLOCKED", null, mine);
			}
			if (friends.contains(userId)) {
				return new View(userId, "FRIENDS", null, false);
			}
			FriendRequest request = pending.get(userId);
			if (request == null) {
				return new View(userId, "NONE", null, false);
			}
			String status = request.getRequesterId().equals(viewerId) ? "OUTGOING" : "INCOMING";
			return new View(userId, status, request.getId(), false);
		}).toList();
	}
}
