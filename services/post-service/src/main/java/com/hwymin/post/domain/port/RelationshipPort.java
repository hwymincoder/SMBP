package com.hwymin.post.domain.port;

import java.util.List;
import java.util.UUID;

public interface RelationshipPort {

		record Relationship(boolean friends, boolean blocked) {
		}

		Relationship between(UUID userId, UUID otherId);

		List<UUID> friendIds(UUID userId);
}
