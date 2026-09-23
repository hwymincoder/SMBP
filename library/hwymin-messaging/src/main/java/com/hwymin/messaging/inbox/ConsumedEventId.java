package com.hwymin.messaging.inbox;

import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

/** Khoá chính ghép (event_id, consumer) của consumed_event, dùng với @IdClass. */
public class ConsumedEventId implements Serializable {

	private UUID eventId;
	private String consumer;

	protected ConsumedEventId() {
	}

	public ConsumedEventId(UUID eventId, String consumer) {
		this.eventId = eventId;
		this.consumer = consumer;
	}

	@Override
	public boolean equals(Object o) {
		return o instanceof ConsumedEventId other && Objects.equals(eventId, other.eventId)
				&& Objects.equals(consumer, other.consumer);
	}

	@Override
	public int hashCode() {
		return Objects.hash(eventId, consumer);
	}
}
