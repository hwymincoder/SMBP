package com.hwymin.notification.infrastructure.realtime;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import tools.jackson.databind.ObjectMapper;

/** Nghe kênh Redis trên MỖI instance và đẩy thông báo cho các kết nối SSE đang mở tới instance đó. */
class RedisNotificationRelay implements MessageListener {

	private static final Logger log = LoggerFactory.getLogger(RedisNotificationRelay.class);

	private final SseHub hub;
	private final ObjectMapper mapper;

	RedisNotificationRelay(SseHub hub, ObjectMapper mapper) {
		this.hub = hub;
		this.mapper = mapper;
	}

	@Override
	public void onMessage(Message message, byte[] pattern) {
		try {
			RealtimeMessage realtime = mapper.readValue(message.getBody(), RealtimeMessage.class);
			hub.deliver(realtime.recipientId(), realtime.notification());
		}
		catch (RuntimeException ex) {
			log.warn("Bỏ qua tin realtime không đọc được: {}", ex.toString());
		}
	}
}
