package com.hwymin.feed.application.usecase;

import com.hwymin.feed.domain.ranking.CandidateSignals;
import com.hwymin.feed.domain.ranking.PostFormat;
import com.hwymin.feed.domain.ranking.SocialContext;
import com.hwymin.feed.domain.ranking.Source;
import com.hwymin.feed.domain.repository.CandidateStore;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Component
class CandidateAssembler {

	static final Duration CONNECTED_WINDOW = Duration.ofDays(30);
	static final Duration SUGGESTED_WINDOW = Duration.ofDays(7);
	static final int CONNECTED_LIMIT = 300;
	static final int SUGGESTED_LIMIT = 150;
	static final int SOCIAL_CONTEXT_NAMES = 3;
	static final double DEFAULT_FORMAT_RATE = 0.25;

	private static final CandidateStore.AffinityRow NO_AFFINITY = new CandidateStore.AffinityRow(0, 0, 0);

	private final CandidateStore store;

	CandidateAssembler(CandidateStore store) {
		this.store = store;
	}

	List<CandidateSignals> assemble(UUID viewerId) {
		List<CandidateStore.PostRow> rows = new ArrayList<>(
				store.connected(viewerId, CONNECTED_WINDOW, CONNECTED_LIMIT));
		rows.addAll(store.suggested(viewerId, SUGGESTED_WINDOW, SUGGESTED_LIMIT));
		if (rows.isEmpty()) {
			return List.of();
		}
		Set<UUID> authors = new LinkedHashSet<>();
		List<UUID> postIds = new ArrayList<>(rows.size());
		for (CandidateStore.PostRow row : rows) {
			postIds.add(row.postId());
			if (!row.authorId().equals(viewerId)) {
				authors.add(row.authorId());
			}
		}
		Map<UUID, CandidateStore.AffinityRow> affinities = store.affinities(viewerId, authors);
		Map<UUID, Double> reciprocity = store.reciprocity(viewerId, authors);
		Map<UUID, Long> mutual = store.mutualFriends(viewerId, authors);
		Map<String, CandidateStore.FormatRow> formats = store.formats(viewerId);
		Map<UUID, List<CandidateStore.EngagerRow>> engagers = new HashMap<>();
		for (CandidateStore.EngagerRow engager : store.friendEngagers(viewerId, postIds)) {
			engagers.computeIfAbsent(engager.postId(), id -> new ArrayList<>()).add(engager);
		}
		List<CandidateSignals> candidates = new ArrayList<>(rows.size());
		for (CandidateStore.PostRow row : rows) {
			Source source = source(row, viewerId);
			List<CandidateStore.EngagerRow> postEngagers = engagers.getOrDefault(row.postId(), List.of());
			CandidateStore.AffinityRow affinity = affinities.getOrDefault(row.authorId(), NO_AFFINITY);
			CandidateSignals.Relationship relationship = source == Source.SELF ? CandidateSignals.Relationship.NONE
					: new CandidateSignals.Relationship(source == Source.FRIEND, affinity.score(),
							reciprocity.getOrDefault(row.authorId(), 0.0), affinity.negative(),
							affinity.impressionsNoEngage(), mutual.getOrDefault(row.authorId(), 0L));
			boolean seen = row.seenAt() != null;
			boolean bumped = seen && postEngagers.stream().anyMatch(e -> e.lastAt().isAfter(row.seenAt()));
			PostFormat format = PostFormat.parse(row.format());
			candidates.add(new CandidateSignals(row.postId(), row.authorId(), source, row.postCreatedAt(), format,
					row.contentLength(), row.bait(), row.reactions(), row.comments(), row.velocity(), row.impressions(),
					row.hides(), row.reports(), relationship, formatRate(formats.get(format.name())), seen, bumped,
					row.backfillPrior(), socialContext(postEngagers)));
		}
		return candidates;
	}

	private static Source source(CandidateStore.PostRow row, UUID viewerId) {
		if (row.authorId().equals(viewerId)) {
			return Source.SELF;
		}
		return Source.SUGGESTED.name().equals(row.sourceType()) ? Source.SUGGESTED : Source.FRIEND;
	}

	private static double formatRate(CandidateStore.FormatRow row) {
		if (row == null) {
			return DEFAULT_FORMAT_RATE;
		}
		return (row.engagements() + 1.0) / (row.impressions() + 4.0);
	}

	private static SocialContext socialContext(List<CandidateStore.EngagerRow> engagers) {
		if (engagers.isEmpty()) {
			return null;
		}
		boolean commented = engagers.stream().anyMatch(e -> e.commentCount() > 0);
		List<UUID> names = engagers.stream().limit(SOCIAL_CONTEXT_NAMES).map(CandidateStore.EngagerRow::userId).toList();
		return new SocialContext(commented ? SocialContext.FRIENDS_COMMENTED : SocialContext.FRIENDS_REACTED, names,
				engagers.size());
	}
}
