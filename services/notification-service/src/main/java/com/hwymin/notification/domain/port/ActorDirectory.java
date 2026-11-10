package com.hwymin.notification.domain.port;

import java.util.Optional;
import java.util.UUID;

public interface ActorDirectory {

	record Actor(String displayName, String avatarUrl) {
	}

	Optional<Actor> find(UUID userId);
}
