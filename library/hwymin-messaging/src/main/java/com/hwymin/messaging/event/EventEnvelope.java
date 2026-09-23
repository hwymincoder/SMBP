package com.hwymin.messaging.event;

import tools.jackson.databind.JsonNode;

import java.time.Instant;
import java.util.UUID;

/**
 * Phong bì chuẩn của MỌI event trên Kafka. Library không biết payload là gì (payload-agnostic): producer và consumer
 * tự định nghĩa DTO payload của riêng mình, không dùng chung class.
 *
 * @param eventId     khoá chống trùng của consumer ({@code InboxGuard}). Bằng {@code outbox_event.id} nên KHÔNG đổi
 *                    khi publisher gửi lại; nếu đổi thì consumer không nhận ra bản trùng.
 * @param eventType   trùng tên topic, dạng {@code <domain>.<aggregate>.<event>.v<major>} (xem {@link EventTypes})
 * @param aggregateId id của thực thể sinh ra event (không nhất thiết là partition key)
 * @param occurredAt  lúc nghiệp vụ xảy ra, KHÔNG phải lúc publisher gửi
 * @param payload     JSON thô của nghiệp vụ
 */
public record EventEnvelope(UUID eventId, String eventType, String aggregateId, Instant occurredAt, JsonNode payload) {
}
