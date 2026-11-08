package com.hwymin.notification.api.dto;

import com.hwymin.notification.domain.model.Notification;

import java.time.Instant;
import java.util.UUID;

public record NotificationResponse(UUID id, String type, String subjectType, UUID subjectId, UUID lastActorId,
		String actorName, String actorAvatarUrl, int actorCount, String text, boolean read, Instant createdAt,
		Instant updatedAt) {

	public static NotificationResponse of(Notification n) {
		return new NotificationResponse(n.id(), n.type().name(), n.subjectType().name(), n.subjectId(), n.lastActorId(),
				n.actorName(), n.actorAvatarUrl(), n.actorCount(), text(n), n.readAt() != null, n.createdAt(),
				n.updatedAt());
	}

	private static String text(Notification n) {
		String name = n.actorName() == null ? "Ai đó" : n.actorName();
		String actors = n.actorCount() > 1 ? name + " và " + (n.actorCount() - 1) + " người khác" : name;
		return actors + switch (n.type()) {
			case POST_CREATED -> " đã đăng bài viết mới";
			case COMMENT_CREATED -> " đã bình luận về bài viết của bạn";
			case COMMENT_REPLIED -> " đã trả lời bình luận của bạn";
			case COMMENT_MENTIONED -> " đã nhắc đến bạn trong một bình luận";
			case REACTION_CREATED -> " đã bày tỏ cảm xúc về nội dung của bạn";
			case FRIEND_REQUESTED -> " đã gửi cho bạn lời mời kết bạn";
			case FRIEND_ACCEPTED -> " đã chấp nhận lời mời kết bạn của bạn";
		};
	}
}
