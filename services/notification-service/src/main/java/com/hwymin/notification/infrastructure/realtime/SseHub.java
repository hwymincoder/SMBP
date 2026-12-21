package com.hwymin.notification.infrastructure.realtime;

import com.hwymin.notification.api.dto.NotificationResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Các kết nối SSE đang mở tới CHÍNH instance này (mỗi pod một SseHub riêng trong RAM).
 * <p>
 * Ai gọi {@link #deliver} quyết định thông báo tới được những pod nào
 * (các implementation của {@link com.hwymin.notification.domain.port.NotificationPusher}):
 * {@link LocalNotificationPusher} (1 instance) gọi thẳng; chạy nhiều instance thì {@link RedisNotificationRelay}
 * gọi trên MỌI pod sau khi nhận tin qua Redis Pub/Sub.
 */
@Component
public class SseHub {

	private static final Logger log = LoggerFactory.getLogger(SseHub.class);
	private static final long EMITTER_TIMEOUT_MS = Duration.ofMinutes(30).toMillis();

	private final Map<UUID, List<SseEmitter>> emitters = new ConcurrentHashMap<>();

	public SseEmitter subscribe(UUID userId) {
		SseEmitter emitter = new SseEmitter(EMITTER_TIMEOUT_MS);
		emitters.computeIfAbsent(userId, id -> new CopyOnWriteArrayList<>()).add(emitter);
		Runnable remove = () -> remove(userId, emitter);
		emitter.onCompletion(remove);
		emitter.onTimeout(remove);
		emitter.onError(ex -> remove.run());
		try {
			emitter.send(SseEmitter.event().comment("connected"));
		}
		catch (IOException ex) {
			remove.run();
		}
		return emitter;
	}

	/** Gửi thông báo cho mọi kết nối của {@code recipientId} đang mở tới instance này. Không có kết nối thì bỏ qua. */
	public void deliver(UUID recipientId, NotificationResponse notification) {
		for (SseEmitter emitter : emitters.getOrDefault(recipientId, List.of())) {
			try {
				emitter.send(SseEmitter.event().name("notification").data(notification));
			}
			catch (IOException | IllegalStateException ex) {
				log.debug("Dropping closed SSE stream of {}", recipientId);
				remove(recipientId, emitter);
			}
		}
	}

	@Scheduled(fixedDelayString = "PT25S")
	void heartbeat() {
		emitters.forEach((userId, streams) -> {
			for (SseEmitter emitter : streams) {
				try {
					emitter.send(SseEmitter.event().comment("ping"));
				}
				catch (IOException | IllegalStateException ex) {
					remove(userId, emitter);
				}
			}
		});
	}

	private void remove(UUID userId, SseEmitter emitter) {
		emitters.computeIfPresent(userId, (id, streams) -> {
			streams.remove(emitter);
			return streams.isEmpty() ? null : streams;
		});
	}
}
