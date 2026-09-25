package com.hwymin.post.domain.event;

import java.time.Instant;
import java.util.UUID;

/**
 * Payload của post.post.created.v1. Đây là HỢP ĐỒNG giữa các service, không phải class dùng chung: feed-service tự
 * định nghĩa một bản của nó, chỉ chứa các field nó cần. Nhờ vậy hai service đổi code độc lập, chỉ phải giữ đúng JSON.
 * Thêm field là tương thích ngược; đổi tên/xoá field thì phải ra event mới (.v2).
 * <p>
 * Vì sao file này nằm ở domain/event mà không nằm ở infrastructure/messaging/dto: đây là hợp đồng post-service PHÁT HÀNH
 * và SỞ HỮU. Nó là một phần ngôn ngữ nghiệp vụ của chính service này (use case tạo bài viết là nơi sinh ra nó), nên
 * use case được phép biết tới và service được quyền đổi nó (kèm quy tắc version ở trên). Ngược lại PostCreated của
 * feed-service và FriendshipCreated của orchestrator là hình dạng JSON của một service KHÁC mà ta chỉ phải ĐỌC: đó là
 * chi tiết hạ tầng (cách hiểu một thông điệp từ bên ngoài) nên nằm ở infrastructure/messaging/dto và use case không
 * được thấy chúng.
 */
public record PostCreatedPayload(UUID postId, UUID authorId, String content, Instant createdAt) {
}
