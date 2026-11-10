package com.hwymin.feed.domain.repository;

import com.hwymin.feed.domain.ranking.Reason;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public interface ImpressionStore {

	record Served(UUID postId, UUID authorId, String format, String source, int position, Map<String, Double> features,
			List<Reason> reasons, String modelVersion, double score) {
	}

	record Target(UUID authorId, String format) {
	}

	record Dwell(UUID authorId, String format, long before, long after) {
	}

	record ServedRecord(UUID postId, UUID authorId, String source, Map<String, Double> features, List<Reason> reasons,
			String modelVersion, double score, Instant servedAt, Instant seenAt, long dwellMs) {
	}

	record TrainingRow(Map<String, Double> features, boolean reacted, boolean commented, long dwellMs,
			boolean hidden) {
	}

	void logServed(UUID viewerId, UUID sessionId, List<Served> served);

	Set<UUID> servedInSession(UUID viewerId, UUID sessionId);

	Optional<Target> markSeen(UUID viewerId, UUID postId);

	Optional<Dwell> addDwell(UUID viewerId, UUID postId, long dwellMs);

	Optional<Target> markClicked(UUID viewerId, UUID postId);

	Optional<ServedRecord> find(UUID viewerId, UUID postId);

	Map<UUID, ServedRecord> find(UUID viewerId, Collection<UUID> postIds);

	List<TrainingRow> trainingSamples(Instant since, int limit);
}
