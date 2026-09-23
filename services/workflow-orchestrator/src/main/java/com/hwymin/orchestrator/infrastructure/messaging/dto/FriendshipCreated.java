package com.hwymin.orchestrator.infrastructure.messaging.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.UUID;

/**
 * Bản của orchestrator về payload friend.friendship.created.v1 (friend-service chưa có; test bắn thẳng message).
 * Tự định nghĩa, chỉ khai báo field cần dùng, và bỏ qua field lạ để producer thêm field không làm gãy consumer.
 * <p>
 * Vì sao file này nằm ở infrastructure/messaging/dto mà không nằm ở domain/event: đây là hình dạng JSON của một service
 * KHÁC (friend-service phát hành và sở hữu hợp đồng friend.friendship.created.v1) mà ta chỉ phải ĐỌC. Cách hiểu một
 * thông điệp từ bên ngoài là chi tiết hạ tầng, nên use case không được thấy nó: listener giải mã rồi đưa cho use case
 * những giá trị thường. Ngược lại PostCreatedPayload của post-service nằm ở domain/event vì đó là hợp đồng do chính
 * service ấy phát hành và sở hữu.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record FriendshipCreated(UUID userId, UUID friendId) {
}
