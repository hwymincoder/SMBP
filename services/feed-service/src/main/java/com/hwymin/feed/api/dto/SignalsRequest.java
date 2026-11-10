package com.hwymin.feed.api.dto;

import java.util.List;
import java.util.UUID;

public record SignalsRequest(UUID sessionId, List<Event> events) {

	public record Event(UUID postId, String type, Long dwellMs) {
	}
}
