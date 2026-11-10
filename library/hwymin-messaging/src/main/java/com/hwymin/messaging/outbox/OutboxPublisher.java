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
				break;
			}
		}
	}

	private String toMessage(OutboxEvent event) {
		return codec.toJson(new EventEnvelope(event.getId(), event.getEventType(), event.getAggregateId(),
				event.getOccurredAt(), codec.readTree(event.getPayload())));
	}
}
