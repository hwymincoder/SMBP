package com.hwymin.feed.domain.ranking;

import java.time.Duration;
import java.time.Instant;

public final class Decay {

	public static final Duration VELOCITY_HALF_LIFE = Duration.ofHours(6);
	public static final Duration AFFINITY_HALF_LIFE = Duration.ofDays(30);

	private Decay() {
	}

	public static double weight(double weight, Instant at, Instant now, Duration halfLife) {
		if (at == null || !at.isBefore(now)) {
			return weight;
		}
		double age = Duration.between(at, now).toMillis();
		return weight * Math.pow(0.5, age / halfLife.toMillis());
	}
}
