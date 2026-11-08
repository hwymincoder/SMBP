package com.hwymin.interaction.api.dto;

import java.util.List;

public record ReactionPageResponse(List<ReactionUserResponse> items, String nextCursor) {
}
