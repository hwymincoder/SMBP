package com.hwymin.messaging.event;

import java.util.regex.Pattern;

public final class EventTypes {

	private static final Pattern CONVENTION = Pattern.compile("[a-z][a-z0-9]*(\\.[a-z][a-z0-9]*){2}\\.v[1-9][0-9]*");

	private EventTypes() {
	}

	public static boolean isValid(String eventType) {
		return eventType != null && CONVENTION.matcher(eventType).matches();
	}

	public static String requireValid(String eventType) {
		if (!isValid(eventType)) {
			throw new IllegalArgumentException(
					"event type must look like <domain>.<aggregate>.<event>.v<major> (e.g. post.post.created.v1): "
							+ eventType);
		}
		return eventType;
	}
}
