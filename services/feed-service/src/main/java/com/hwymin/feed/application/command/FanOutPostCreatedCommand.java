package com.hwymin.feed.application.command;

import java.time.Instant;
import java.util.UUID;

/**
 * Đầu vào của use case fan-out: những gì nó cần biết về một post mới, đã được giải mã khỏi thông điệp Kafka. Use case
 * không thấy EventEnvelope hay JSON của post-service (hạ tầng), chỉ thấy các giá trị này.
 *
 * @param eventId id của event, dùng cho InboxGuard để không xử lý trùng
 */
public record FanOutPostCreatedCommand(UUID eventId, UUID postId, UUID authorId, Instant createdAt) {
}
