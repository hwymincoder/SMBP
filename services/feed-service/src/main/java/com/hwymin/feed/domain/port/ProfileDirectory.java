package com.hwymin.feed.domain.port;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;

public interface ProfileDirectory {

	record Profile(UUID id, String displayName, String avatarUrl) {
	}

	Map<UUID, Profile> profiles(Collection<UUID> userIds);
}
