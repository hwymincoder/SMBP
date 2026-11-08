package com.hwymin.feed.domain.port;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

public interface FeedCache {

	Optional<String> get(UUID userId, String field);

	void put(UUID userId, String field, String json);

	void evict(Collection<UUID> userIds);
}
