package com.hwymin.notification.domain.port;

import com.hwymin.notification.domain.model.Notification;

public interface NotificationPusher {

	void push(Notification notification);
}
