package com.hwymin.interaction.api.dto;

import java.util.UUID;

public record ReactRequest(String targetType, UUID targetId, String reactionType) {
}
