package com.hwymin.messaging.event;

import java.util.regex.Pattern;

/**
 * Quy ước tên event/topic: {@code <domain>.<aggregate>.<event>.v<major>}, ví dụ {@code post.post.created.v1}.
 * <p>
 * Tên event chính là tên topic, nên không cần bảng ánh xạ event -> topic. Chỉ tăng {@code major} khi đổi payload theo
 * cách phá vỡ consumer cũ (đổi/xoá field); thêm field là tương thích ngược, giữ nguyên version.
 */
public final class EventTypes {

	private static final Pattern CONVENTION = Pattern.compile("[a-z][a-z0-9]*(\\.[a-z][a-z0-9]*){2}\\.v[1-9][0-9]*");

	private EventTypes() {
	}

	public static boolean isValid(String eventType) {
		return eventType != null && CONVENTION.matcher(eventType).matches();
	}

	/** Fail ngay lúc GHI outbox, để tên sai không lọt tới Kafka rồi mới bị phát hiện. */
	public static String requireValid(String eventType) {
		if (!isValid(eventType)) {
			throw new IllegalArgumentException(
					"event type must look like <domain>.<aggregate>.<event>.v<major> (e.g. post.post.created.v1): "
							+ eventType);
		}
		return eventType;
	}
}
