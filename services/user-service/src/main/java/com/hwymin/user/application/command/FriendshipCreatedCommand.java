package com.hwymin.user.application.command;

import java.util.UUID;

public record FriendshipCreatedCommand(UUID userId, UUID friendId) {
}
