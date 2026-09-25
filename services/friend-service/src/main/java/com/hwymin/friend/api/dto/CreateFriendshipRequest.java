package com.hwymin.friend.api.dto;

import java.util.UUID;

public record CreateFriendshipRequest(UUID userId, UUID friendId) {
}
