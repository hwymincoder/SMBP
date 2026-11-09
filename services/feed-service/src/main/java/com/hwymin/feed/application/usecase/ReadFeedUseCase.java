package com.hwymin.feed.application.usecase;

import com.hwymin.feed.domain.port.FeedSessionStore;
import com.hwymin.feed.domain.ranking.CandidateSignals;
import com.hwymin.feed.domain.ranking.FeatureExtractor;
import com.hwymin.feed.domain.ranking.FeedRanker;
import com.hwymin.feed.domain.ranking.PredictionModel;
import com.hwymin.feed.domain.ranking.RankedPost;
import com.hwymin.feed.domain.repository.ImpressionStore;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Service
public class ReadFeedUseCase {

	static final int BATCH_SIZE = 60;

	private final CandidateAssembler assembler;
	private final RankingModelProvider models;
	private final FeedSessionStore sessions;
	private final ImpressionStore impressions;
	private final FeedHydrator hydrator;

	public ReadFeedUseCase(CandidateAssembler assembler, RankingModelProvider models, FeedSessionStore sessions,
			ImpressionStore impressions, FeedHydrator hydrator) {
		this.assembler = assembler;
		this.models = models;
		this.sessions = sessions;
		this.impressions = impressions;
		this.hydrator = hydrator;
	}

	public FeedPage read(UUID viewerId, String cursor, int limit) {
		FeedCursor at = cursor == null ? FeedCursor.start() : FeedCursor.decode(cursor);
		UUID sessionId = at.sessionId();
		int batch = at.batch();
		int offset = at.offset();
		List<FeedSessionStore.SessionItem> items;
		if (cursor == null) {
			items = build(viewerId, sessionId, batch, Set.of());
		}
		else {
			Optional<List<FeedSessionStore.SessionItem>> stored = sessions.load(viewerId, sessionId, batch);
			if (stored.isPresent()) {
				items = stored.get();
			}
			else {
				items = build(viewerId, sessionId, batch, impressions.servedInSession(viewerId, sessionId));
				offset = 0;
			}
		}
		List<FeedSessionStore.SessionItem> page = new ArrayList<>(limit);
		List<Integer> positions = new ArrayList<>(limit);
		boolean more = true;
		while (page.size() < limit) {
			if (offset >= items.size()) {
				if (items.size() < BATCH_SIZE) {
					more = false;
					break;
				}
				Set<UUID> exclude = new HashSet<>(impressions.servedInSession(viewerId, sessionId));
				items.forEach(i -> exclude.add(i.postId()));
				batch++;
				offset = 0;
				items = build(viewerId, sessionId, batch, exclude);
				if (items.isEmpty()) {
					more = false;
					break;
				}
			}
			int end = Math.min(items.size(), offset + limit - page.size());
			for (int i = offset; i < end; i++) {
				page.add(items.get(i));
				positions.add(batch * BATCH_SIZE + i);
			}
			offset = end;
		}
		if (more && offset >= items.size() && items.size() < BATCH_SIZE) {
			more = false;
		}
		logServed(viewerId, sessionId, page, positions);
		List<FeedPage.Item> hydrated = hydrator.hydrate(page.stream()
				.map(i -> new FeedHydrator.Row(i.postId(), i.source(), i.reasons(), i.socialContext(), i.seenBefore()))
				.toList(), viewerId);
		return new FeedPage(hydrated, more ? new FeedCursor(sessionId, batch, offset).encode() : null, sessionId);
	}

	private List<FeedSessionStore.SessionItem> build(UUID viewerId, UUID sessionId, int batch, Set<UUID> exclude) {
		List<CandidateSignals> candidates = assembler.assemble(viewerId).stream()
				.filter(c -> !exclude.contains(c.postId())).toList();
		PredictionModel model = models.current();
		long seed = sessionId.getMostSignificantBits() ^ sessionId.getLeastSignificantBits() ^ batch;
		List<RankedPost> ranked = FeedRanker.rank(candidates, model, Instant.now(), BATCH_SIZE, seed);
		String version = model.version();
		List<FeedSessionStore.SessionItem> items = ranked.stream().map(r -> {
			CandidateSignals c = r.signals();
			return new FeedSessionStore.SessionItem(c.postId(), c.authorId(), c.format().name(), c.source().name(),
					r.score(), r.inSeenTier(), r.reasons(), c.socialContext(),
					FeatureExtractor.toMap(r.features()), version);
		}).toList();
		sessions.save(viewerId, sessionId, batch, items);
		return items;
	}

	private void logServed(UUID viewerId, UUID sessionId, List<FeedSessionStore.SessionItem> page,
			List<Integer> positions) {
		List<ImpressionStore.Served> served = new ArrayList<>(page.size());
		for (int i = 0; i < page.size(); i++) {
			FeedSessionStore.SessionItem item = page.get(i);
			served.add(new ImpressionStore.Served(item.postId(), item.authorId(), item.format(), item.source(),
					positions.get(i), item.features(), item.reasons(), item.modelVersion(), item.score()));
		}
		impressions.logServed(viewerId, sessionId, served);
	}
}
