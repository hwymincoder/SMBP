package com.hwymin.notification.api.controller;

import com.hwymin.notification.api.dto.NotificationResponse;
import com.hwymin.notification.application.exception.ServiceException;
import com.hwymin.notification.application.usecase.ReadNotificationsUseCase;
import com.hwymin.notification.infrastructure.realtime.SseHub;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/notifications")
class NotificationController {

	private static final int MAX_LIMIT = 50;

	record NotificationPageResponse(List<NotificationResponse> items, String nextCursor) {
	}

	private final ReadNotificationsUseCase notifications;
	private final SseHub hub;

	NotificationController(ReadNotificationsUseCase notifications, SseHub hub) {
		this.notifications = notifications;
		this.hub = hub;
	}

	@GetMapping
	NotificationPageResponse list(@AuthenticationPrincipal Jwt jwt, @RequestParam(required = false) String cursor,
			@RequestParam(defaultValue = "20") int limit) {
		if (limit < 1 || limit > MAX_LIMIT) {
			throw new ServiceException(400, "INVALID_REQUEST", "limit must be between 1 and " + MAX_LIMIT);
		}
		ReadNotificationsUseCase.NotificationPage page = notifications.list(currentUser(jwt),
				cursor == null || cursor.isBlank() ? null : cursor, limit);
		return new NotificationPageResponse(page.items().stream().map(NotificationResponse::of).toList(),
				page.nextCursor());
	}

	@GetMapping("/unread-count")
	Map<String, Long> unreadCount(@AuthenticationPrincipal Jwt jwt) {
		return Map.of("unread", notifications.countUnread(currentUser(jwt)));
	}

	@PatchMapping("/{id}/read")
	Map<String, Boolean> markRead(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
		notifications.markRead(id, currentUser(jwt));
		return Map.of("read", true);
	}

	@PatchMapping("/read-all")
	Map<String, Integer> markAllRead(@AuthenticationPrincipal Jwt jwt) {
		return Map.of("updated", notifications.markAllRead(currentUser(jwt)));
	}

	@GetMapping(path = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
	SseEmitter stream(@AuthenticationPrincipal Jwt jwt) {
		return hub.subscribe(currentUser(jwt));
	}

	private static UUID currentUser(Jwt jwt) {
		try {
			return UUID.fromString(jwt.getSubject());
		}
		catch (RuntimeException ex) {
			throw new ServiceException(401, "UNAUTHORIZED", "token subject is not a user id");
		}
	}
}
