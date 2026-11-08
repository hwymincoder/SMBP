package com.hwymin.feed.infrastructure.cache;

import com.hwymin.feed.domain.port.FeedCache;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

@Component
class RedisFeedCache implements FeedCache {

	private static final Logger log = LoggerFactory.getLogger(RedisFeedCache.class);
	private static final Duration TTL = Duration.ofSeconds(30);

	private final StringRedisTemplate redis;

	RedisFeedCache(StringRedisTemplate redis) {
		this.redis = redis;
	}

	@Override
	public Optional<String> get(UUID userId, String field) {
		try {
			return Optional.ofNullable(redis.<String, String>opsForHash().get(key(userId), field));
		}
		catch (DataAccessException ex) {
			log.warn("Feed cache read failed: {}", ex.toString());
			return Optional.empty();
		}
	}

	@Override
	public void put(UUID userId, String field, String json) {
		try {
			redis.<String, String>opsForHash().put(key(userId), field, json);
			redis.expire(key(userId), TTL);
		}
		catch (DataAccessException ex) {
			log.warn("Feed cache write failed: {}", ex.toString());
		}
	}

	@Override
	public void evict(Collection<UUID> userIds) {
		if (userIds.isEmpty()) {
			return;
		}
		try {
			redis.delete(userIds.stream().map(RedisFeedCache::key).toList());
		}
		catch (DataAccessException ex) {
			log.warn("Feed cache eviction failed: {}", ex.toString());
		}
	}

	private static String key(UUID userId) {
		return "feed:" + userId;
	}
}
