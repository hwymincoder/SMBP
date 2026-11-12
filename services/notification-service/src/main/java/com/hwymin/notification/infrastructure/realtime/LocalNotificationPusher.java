package com.hwymin.notification.infrastructure.realtime;

import com.hwymin.notification.api.dto.NotificationResponse;
import com.hwymin.notification.domain.model.Notification;
import com.hwymin.notification.domain.port.NotificationPusher;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Chạy 1 instance (local, Docker Compose): đẩy thẳng cho kết nối SSE trong cùng process, không cần Redis.
 * Chạy nhiều instance thì bật {@code notification.realtime.redis-fanout} để dùng {@link RedisNotificationPusher}.
 */
@Component
@ConditionalOnProperty(name = RedisRealtimeConfig.ENABLED_PROPERTY, havingValue = "false", matchIfMissing = true)
class LocalNotificationPusher implements NotificationPusher {

	private final SseHub hub;

	LocalNotificationPusher(SseHub hub) {
		this.hub = hub;
	}

	@Override
	public void push(Notification notification) {
		hub.deliver(notification.recipientId(), NotificationResponse.of(notification));
	}
}
