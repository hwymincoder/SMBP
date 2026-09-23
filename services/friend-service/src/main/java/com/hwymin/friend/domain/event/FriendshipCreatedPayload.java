package com.hwymin.friend.domain.event;

import java.time.Instant;
import java.util.UUID;

/**
 * Payload của friend.friendship.created.v1. Đây là HỢP ĐỒNG giữa các service, không phải class dùng chung:
 * workflow-orchestrator tự định nghĩa một bản của nó (FriendshipCreated), chỉ chứa field nó cần. Nhờ vậy hai service
 * đổi code độc lập, chỉ phải giữ đúng JSON. Thêm field là tương thích ngược; đổi tên/xoá field thì phải ra event mới (.v2).
 * <p>
 * Vì sao file này nằm ở domain/event mà không nằm ở infrastructure/messaging/dto: đây là hợp đồng friend-service PHÁT
 * HÀNH và SỞ HỮU. Nó là một phần ngôn ngữ nghiệp vụ của chính service này (use case tạo bạn bè là nơi sinh ra nó), nên
 * use case được phép biết tới và service được quyền đổi nó (kèm quy tắc version ở trên). Ngược lại FriendshipCreated ở
 * workflow-orchestrator là hình dạng JSON mà service KHÁC (chính file này) phát ra và orchestrator chỉ phải ĐỌC: đó là
 * chi tiết hạ tầng nên nằm ở infrastructure/messaging/dto của orchestrator, use case ở đó không được thấy nó.
 */
public record FriendshipCreatedPayload(UUID friendshipId, UUID userId, UUID friendId, Instant createdAt) {
}
