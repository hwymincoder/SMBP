package com.hwymin.notification.infrastructure.realtime;

import com.hwymin.notification.domain.model.Notification;
import com.hwymin.notification.domain.port.NotificationPusher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import tools.jackson.databind.ObjectMapper;

/**
 * Chạy nhiều instance: phát thông báo lên kênh Redis để MỌI instance (kể cả chính nó) nhận và đẩy cho kết nối SSE
 * của mình ({@link RedisNotificationRelay}). Nhờ vậy người dùng nối SSE vào pod nào cũng nhận được, dù sự kiện Kafka
 * được xử lý ở pod khác.
 * <p>
 * Realtime là "cố gắng hết sức": thông báo đã lưu DB trước đó (gọi sau commit), Redis lỗi thì chỉ ghi log,
 * người dùng vẫn thấy thông báo khi tải lại danh sách.
 */
class RedisNotificationPusher implements NotificationPusher {

	private static final Logger log = LoggerFactory.getLogger(RedisNotificationPusher.class);

	private final StringRedisTemplate redis;
	private final ObjectMapper mapper;

	RedisNotificationPusher(StringRedisTemplate redis, ObjectMapper mapper) {
		this.redis = redis;
		this.mapper = mapper;
	}

	@Override
	public void push(Notification notification) {
		try {
			redis.convertAndSend(RedisRealtimeConfig.CHANNEL, mapper.writeValueAsString(RealtimeMessage.of(notification)));
		}
		catch (RuntimeException ex) {
			log.warn("Không phát được thông báo {} qua Redis: {}", notification.id(), ex.toString());
		}
	}
}
