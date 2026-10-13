package com.hwymin.user.infrastructure.messaging.dto;

import java.util.UUID;

/** Payload của friend.friendship.created.v1 - hợp đồng do friend-service sở hữu; ở đây chỉ đọc field cần dùng. */
public record FriendshipCreated(UUID userId, UUID friendId) {
}
