package com.hwymin.notification.infrastructure.realtime;

import com.hwymin.notification.domain.port.NotificationPusher;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import tools.jackson.databind.ObjectMapper;

/**
 * Thông báo realtime khi chạy NHIỀU instance (Kubernetes: KEDA scale, deploy canary).
 * <pre>
 * Kafka ─▶ pod A lưu DB ─▶ publish "notification:realtime" (Redis)
 *                              ├─▶ pod A: SseHub.deliver(...)
 *                              ├─▶ pod B: SseHub.deliver(...)
 *                              └─▶ pod C: SseHub.deliver(...)
 * </pre>
 * Bật bằng {@code notification.realtime.redis-fanout=true} (biến NOTIFICATION_REALTIME_REDIS_FANOUT).
 */
@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(name = RedisRealtimeConfig.ENABLED_PROPERTY, havingValue = "true")
class RedisRealtimeConfig {

	static final String ENABLED_PROPERTY = "notification.realtime.redis-fanout";
	static final String CHANNEL = "notification:realtime";

	@Bean
	NotificationPusher redisNotificationPusher(StringRedisTemplate redis, ObjectMapper mapper) {
		return new RedisNotificationPusher(redis, mapper);
	}

	@Bean
	RedisMessageListenerContainer notificationRealtimeListener(RedisConnectionFactory connections, SseHub hub,
			ObjectMapper mapper) {
		RedisMessageListenerContainer container = new RedisMessageListenerContainer();
		container.setConnectionFactory(connections);
		container.addMessageListener(new RedisNotificationRelay(hub, mapper), new ChannelTopic(CHANNEL));
		return container;
	}
}
