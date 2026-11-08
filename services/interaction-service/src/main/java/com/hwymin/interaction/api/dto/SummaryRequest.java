package com.hwymin.interaction.api.dto;

import java.util.List;
import java.util.UUID;

public record SummaryRequest(UUID viewerId, List<TargetRef> targets) {
}
