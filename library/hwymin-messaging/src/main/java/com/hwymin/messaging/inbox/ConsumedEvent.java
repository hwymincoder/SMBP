package com.hwymin.messaging.inbox;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/**
 * Một dòng consumed_event: "consumer này đã xử lý event này". PK = (event_id, consumer), nên một event được nhiều
 * consumer khác nhau xử lý độc lập, mỗi consumer chỉ một lần. Chỉ để đọc/kiểm tra; việc ghi đi qua
 * {@link InboxGuard} bằng INSERT ... ON CONFLICT chứ không qua entity.
 */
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
