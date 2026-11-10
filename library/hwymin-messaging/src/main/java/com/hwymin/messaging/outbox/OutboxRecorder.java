package com.hwymin.messaging.outbox;

import com.hwymin.messaging.event.EventCodec;
import com.hwymin.messaging.event.EventTypes;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

public class OutboxRecorder {

	private final OutboxEventRepository repository;
	private final EventCodec codec;

	public OutboxRecorder(OutboxEventRepository repository, EventCodec codec) {
		this.repository = repository;
		this.codec = codec;
	}

	@Transactional(propagation = Propagation.MANDATORY)
	public OutboxEvent record(String aggregateType, String aggregateId, String eventType, String partitionKey,
			Object payload) {
		OutboxEvent event = new OutboxEvent(aggregateType, aggregateId, EventTypes.requireValid(eventType),
				partitionKey, codec.toJson(payload), Instant.now());
		return repository.save(event);
	}
}
