package com.hwymin.messaging.outbox;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

/**
 * Một dòng trong bảng {@code outbox_event} của service SỞ HỮU nó (mỗi service producer có bảng riêng trong DB riêng).
 * Dòng này được ghi CÙNG transaction với dữ liệu nghiệp vụ; {@link OutboxPublisher} mới là bên gửi lên Kafka.
 */
@Entity
@Table(name = "outbox_event")
public class OutboxEvent {

	/** Sinh lúc persist (không tự gán) để Spring Data dùng persist thay vì merge, tránh một câu SELECT thừa. */
	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@Column(name = "aggregate_type", nullable = false)
	private String aggregateType;

	@Column(name = "aggregate_id", nullable = false)
	private String aggregateId;

	/** Bằng tên topic, xem EventTypes. */
	@Column(name = "event_type", nullable = false)
	private String eventType;

	/**
	 * Khoá partition của Kafka. Tách khỏi aggregate_id vì thứ tự cần giữ có thể theo thực thể KHÁC aggregate
	 * (post.created: aggregate là bài viết, nhưng cần thứ tự theo tác giả). Publisher không đọc payload nên
	 * producer phải nói rõ khoá ở đây.
	 */
	@Column(name = "partition_key", nullable = false)
	private String partitionKey;

	/** Lưu jsonb để truy vấn/kiểm tra được bằng SQL; ở Java giữ nguyên chuỗi JSON. */
	@JdbcTypeCode(SqlTypes.JSON)
	@Column(nullable = false, columnDefinition = "jsonb")
	private String payload;

	@Column(name = "occurred_at", nullable = false)
	private Instant occurredAt;

	@Column(name = "published_at")
	private Instant publishedAt;

	@Column(nullable = false)
	private int attempts;

	protected OutboxEvent() {
	}

	public OutboxEvent(String aggregateType, String aggregateId, String eventType, String partitionKey, String payload,
			Instant occurredAt) {
		this.aggregateType = aggregateType;
		this.aggregateId = aggregateId;
		this.eventType = eventType;
		this.partitionKey = partitionKey;
		this.payload = payload;
		this.occurredAt = occurredAt;
	}

	void markPublished(Instant at) {
		this.publishedAt = at;
	}

	void recordFailedAttempt() {
		this.attempts++;
	}

	public UUID getId() {
		return id;
	}

	public String getAggregateType() {
		return aggregateType;
	}

	public String getAggregateId() {
		return aggregateId;
	}

	public String getEventType() {
		return eventType;
	}

	public String getPartitionKey() {
		return partitionKey;
	}

	public String getPayload() {
		return payload;
	}

	public Instant getOccurredAt() {
		return occurredAt;
	}

	public Instant getPublishedAt() {
		return publishedAt;
	}

	public int getAttempts() {
		return attempts;
	}
}
