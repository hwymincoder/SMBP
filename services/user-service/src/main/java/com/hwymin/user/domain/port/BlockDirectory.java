package com.hwymin.user.domain.port;

import java.util.Set;
import java.util.UUID;

/** Block relations, owned by friend-service. */
public interface BlockDirectory {

	/**
	 * Users who have blocked {@code userId}. They must not appear in that user's search results and their profile
	 * must look missing (404) to that user. One direction only: the blocker can still find and open the profile of
	 * the person they blocked (to unblock them).
	 */
	Set<UUID> blockersOf(UUID userId);
}
