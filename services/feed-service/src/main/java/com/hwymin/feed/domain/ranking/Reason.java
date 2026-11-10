package com.hwymin.feed.domain.ranking;

public record Reason(String code, long count) {

	public static final String OWN_POST = "OWN_POST";
	public static final String NEW_ACTIVITY = "NEW_ACTIVITY";
	public static final String FRIENDS_ENGAGED = "FRIENDS_ENGAGED";
	public static final String CLOSE_FRIEND = "CLOSE_FRIEND";
	public static final String MUTUAL_FRIENDS = "MUTUAL_FRIENDS";
	public static final String FORMAT_PREFERENCE = "FORMAT_PREFERENCE";
	public static final String TRENDING = "TRENDING";
	public static final String POPULAR = "POPULAR";
	public static final String RECENT = "RECENT";
	public static final String FRIEND_POST = "FRIEND_POST";
	public static final String SUGGESTED = "SUGGESTED";

	public static Reason of(String code) {
		return new Reason(code, 0);
	}
}
