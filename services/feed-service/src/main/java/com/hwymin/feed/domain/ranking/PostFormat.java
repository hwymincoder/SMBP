package com.hwymin.feed.domain.ranking;

public enum PostFormat {
	TEXT,
	PHOTO,
	ALBUM;

	public static PostFormat of(int mediaCount) {
		if (mediaCount <= 0) {
			return TEXT;
		}
		return mediaCount == 1 ? PHOTO : ALBUM;
	}

	public static PostFormat parse(String value) {
		if (value == null) {
			return TEXT;
		}
		try {
			return valueOf(value);
		}
		catch (IllegalArgumentException ex) {
			return TEXT;
		}
	}
}
