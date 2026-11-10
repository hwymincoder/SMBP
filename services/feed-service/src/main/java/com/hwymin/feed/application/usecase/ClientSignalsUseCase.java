package com.hwymin.feed.application.usecase;

import com.hwymin.feed.domain.repository.ImpressionStore;
import com.hwymin.feed.domain.repository.RankingSignalStore;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class ClientSignalsUseCase {

	public static final Set<String> TYPES = Set.of("IMPRESSION", "DWELL", "CLICK", "OPEN_COMMENTS", "OPEN_MEDIA",
			"PROFILE_CLICK");
	static final long MAX_DWELL_MS = 60_000;
	static final long LONG_DWELL_MS = 5_000;
	static final double LONG_DWELL_AFFINITY = 0.3;
	static final double CLICK_AFFINITY = 0.5;
	static final double PROFILE_CLICK_AFFINITY = 1.0;

	public record Signal(UUID postId, String type, long dwellMs) {
	}

	private final ImpressionStore impressions;
	private final RankingSignalStore signals;

	public ClientSignalsUseCase(ImpressionStore impressions, RankingSignalStore signals) {
		this.impressions = impressions;
		this.signals = signals;
	}

	@Transactional
	public int record(UUID viewerId, List<Signal> events) {
		int applied = 0;
		for (Signal event : events) {
			if (apply(viewerId, event)) {
				applied++;
			}
		}
		return applied;
	}

	private boolean apply(UUID viewerId, Signal event) {
		return switch (event.type()) {
			case "IMPRESSION" -> impressions.markSeen(viewerId, event.postId()).map(t -> {
				signals.addImpression(event.postId());
				signals.addFormatActivity(viewerId, t.format(), 1, 0, 0);
				if (!t.authorId().equals(viewerId)) {
					signals.addUnengagedImpression(viewerId, t.authorId());
				}
				return true;
			}).orElse(false);
			case "DWELL" -> {
				long ms = Math.max(0, Math.min(MAX_DWELL_MS, event.dwellMs()));
				yield ms > 0 && impressions.addDwell(viewerId, event.postId(), ms).map(d -> {
					signals.addFormatActivity(viewerId, d.format(), 0, 0, ms);
					if (!d.authorId().equals(viewerId) && d.before() < LONG_DWELL_MS && d.after() >= LONG_DWELL_MS) {
						signals.addAffinity(viewerId, d.authorId(), LONG_DWELL_AFFINITY);
					}
					return true;
				}).orElse(false);
			}
			default -> impressions.markClicked(viewerId, event.postId()).map(t -> {
				signals.addFormatActivity(viewerId, t.format(), 0, 1, 0);
				if (!t.authorId().equals(viewerId)) {
					signals.addAffinity(viewerId, t.authorId(),
							"PROFILE_CLICK".equals(event.type()) ? PROFILE_CLICK_AFFINITY : CLICK_AFFINITY);
				}
				return true;
			}).orElse(false);
		};
	}
}
