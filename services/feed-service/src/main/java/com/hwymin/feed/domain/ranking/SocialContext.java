package com.hwymin.feed.domain.ranking;

import java.util.List;
import java.util.UUID;

public record SocialContext(String type, List<UUID> userIds, long total) {

	public static final String FRIENDS_COMMENTED = "FRIENDS_COMMENTED";
	public static final String FRIENDS_REACTED = "FRIENDS_REACTED";
}
