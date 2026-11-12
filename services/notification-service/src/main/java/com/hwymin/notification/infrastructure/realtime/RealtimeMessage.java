package com.hwymin.notification.infrastructure.realtime;

import com.hwymin.notification.api.dto.NotificationResponse;
import com.hwymin.notification.domain.model.Notification;

import java.util.UUID;

/** Tin gửi qua Redis Pub/Sub giữa các instance: người nhận + nội dung đã sẵn sàng gửi xuống trình duyệt. */
record RealtimeMessage(UUID recipientId, NotificationResponse notification) {

	static RealtimeMessage of(Notification notification) {
		return new RealtimeMessage(notification.recipientId(), NotificationResponse.of(notification));
	}
}
