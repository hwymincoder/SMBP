package com.hwymin.messaging.inbox;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "consumed_event")
@IdClass(ConsumedEventId.class)
public class ConsumedEvent {

	@Id
	@Column(name = "event_id")
	private UUID eventId;

	@Id
	@Column(name = "consumer")
	private String consumer;

	@Column(name = "consumed_at", nullable = false)
	private Instant consumedAt;

	protected ConsumedEvent() {
	}

	public UUID getEventId() {
		return eventId;
	}

	public String getConsumer() {
		return consumer;
	}

	public Instant getConsumedAt() {
		return consumedAt;
	}
}
