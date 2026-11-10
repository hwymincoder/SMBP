package com.hwymin.notification.domain.port;

import java.util.List;
import java.util.UUID;

public interface FriendDirectory {

	List<UUID> friendIds(UUID userId);
}
