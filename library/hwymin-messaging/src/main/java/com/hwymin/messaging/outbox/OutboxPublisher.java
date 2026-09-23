package com.hwymin.messaging.outbox;

import com.hwymin.messaging.event.EventCodec;
import com.hwymin.messaging.event.EventEnvelope;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Bên DUY NHẤT được gửi event lên Kafka: định kỳ lấy các dòng outbox chưa publish, gửi, rồi đánh dấu published_at.
 * <p>
 * Đảm bảo at-least-once: nếu tiến trình chết sau khi Kafka đã nhận nhưng trước khi commit published_at thì dòng đó
 * được gửi lại, nên consumer BẮT BUỘC chống trùng bằng eventId (xem InboxGuard). Đó là lý do outbox không đạt
 * exactly-once và không cố giả vờ.
 */
public class OutboxPublisher {

	private static final Logger log = LoggerFactory.getLogger(OutboxPublisher.class);

	private final OutboxEventRepository repository;
	private final KafkaTemplate<String, String> kafka;
	private final EventCodec codec;
	private final TransactionTemplate transaction;
	private final OutboxProperties properties;
	private final Clock clock;

	public OutboxPublisher(OutboxEventRepository repository, KafkaTemplate<String, String> kafka, EventCodec codec,
			TransactionTemplate transaction, OutboxProperties properties, Clock clock) {
		this.repository = repository;
		this.kafka = kafka;
		this.codec = codec;
		this.transaction = transaction;
		this.properties = properties;
		this.clock = clock;
	}

	// fixedDelay (không phải fixedRate): lượt sau chỉ bắt đầu khi lượt trước xong, nên một instance không tự chạy chồng.
	@Scheduled(fixedDelayString = "${hwymin.outbox.poll-interval:PT0.5S}")
	public void publishPending() {
		transaction.executeWithoutResult(status -> publishBatch());
	}

	private void publishBatch() {
		List<OutboxEvent> batch = repository.lockNextBatch(properties.batchSize());
		for (OutboxEvent event : batch) {
			try {
				kafka.send(event.getEventType(), event.getPartitionKey(), toMessage(event))
						.get(properties.sendTimeout().toMillis(), TimeUnit.MILLISECONDS);
				event.markPublished(clock.instant());
			}
			catch (Exception ex) {
				if (ex instanceof InterruptedException) {
					Thread.currentThread().interrupt();
				}
				event.recordFailedAttempt();
				log.warn("Outbox event {} ({}) not published, attempt {}: {}", event.getId(), event.getEventType(),
						event.getAttempts(), ex.toString());
				// Dừng cả lô tại lỗi đầu tiên: nếu cứ gửi tiếp các event sau thì event cùng khoá partition có thể
				// đến Kafka trước event đã lỗi, đảo thứ tự. Các dòng còn lại được thử lại ở lượt sau.
				break;
			}
		}
	}

	private String toMessage(OutboxEvent event) {
		return codec.toJson(new EventEnvelope(event.getId(), event.getEventType(), event.getAggregateId(),
				event.getOccurredAt(), codec.readTree(event.getPayload())));
	}
}
