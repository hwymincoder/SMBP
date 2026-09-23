package com.hwymin.feed.infrastructure.messaging.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.Instant;
import java.util.UUID;

/**
 * Bản của feed-service về payload post.post.created.v1: tự định nghĩa, KHÔNG dùng class của post-service, và chỉ khai
 * báo field feed cần (không có content). Producer thêm field mới thì bản này vẫn đọc được nhờ bỏ qua field lạ
 * (đọc "rộng lượng"); hai service chỉ phải thống nhất JSON, không thống nhất code.
 * <p>
 * Vì sao file này nằm ở infrastructure/messaging/dto mà không nằm ở domain/event: đây là hình dạng JSON của một service
 * KHÁC (post-service phát hành và sở hữu hợp đồng post.post.created.v1) mà ta chỉ phải ĐỌC. Cách hiểu một thông điệp từ
 * bên ngoài là chi tiết hạ tầng, nên use case không được thấy nó: listener giải mã rồi đưa cho use case những giá trị
 * thường. Ngược lại PostCreatedPayload của post-service nằm ở domain/event vì đó là hợp đồng do chính service ấy
 * phát hành và sở hữu.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PostCreated(UUID postId, UUID authorId, Instant createdAt) {
}
