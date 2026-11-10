package com.hwymin.feed.infrastructure.cache;

import com.hwymin.feed.domain.port.FeedSessionStore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
class RedisFeedSessionStore implements FeedSessionStore {

	private static final Logger log = LoggerFactory.getLogger(RedisFeedSessionStore.class);
	private static final Duration TTL = Duration.ofMinutes(30);
	private static final TypeReference<List<SessionItem>> ITEMS = new TypeReference<>() {
	};

	private final StringRedisTemplate redis;
	private final ObjectMapper mapper;

	RedisFeedSessionStore(StringRedisTemplate redis, ObjectMapper mapper) {
		this.redis = redis;
		this.mapper = mapper;
	}

	@Override
	public void save(UUID viewerId, UUID sessionId, int batch, List<SessionItem> items) {
		try {
			redis.opsForValue().set(key(viewerId, sessionId, batch), mapper.writeValueAsString(items), TTL);
		}
		catch (DataAccessException ex) {
			log.warn("Feed session write failed: {}", ex.toString());
		}
	}

	@Override
	public Optional<List<SessionItem>> load(UUID viewerId, UUID sessionId, int batch) {
		try {
			String json = redis.opsForValue().get(key(viewerId, sessionId, batch));
			return json == null ? Optional.empty() : Optional.of(mapper.readValue(json, ITEMS));
		}
		catch (DataAccessException | JacksonException ex) {
			log.warn("Feed session read failed: {}", ex.toString());
			return Optional.empty();
		}
	}

	private static String key(UUID viewerId, UUID sessionId, int batch) {
		return "feed:session:" + viewerId + ":" + sessionId + ":" + batch;
	}
}
