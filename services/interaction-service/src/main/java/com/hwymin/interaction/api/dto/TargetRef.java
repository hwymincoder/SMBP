package com.hwymin.interaction.api.dto;

import java.util.UUID;

public record TargetRef(String targetType, UUID targetId) {
}
