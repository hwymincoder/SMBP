package com.hwymin.feed.application.usecase;

import com.hwymin.feed.domain.ranking.PredictionModel;
import com.hwymin.feed.domain.repository.RankingModelStore;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;

@Component
class RankingModelProvider {

	static final Duration REFRESH = Duration.ofMinutes(1);

	private final RankingModelStore store;
	private volatile PredictionModel model;
	private volatile Instant loadedAt = Instant.EPOCH;

	RankingModelProvider(RankingModelStore store) {
		this.store = store;
	}

	PredictionModel current() {
		if (model == null || Instant.now().isAfter(loadedAt.plus(REFRESH))) {
			refresh();
		}
		return model;
	}

	void refresh() {
		model = PredictionModel.withLearned(store.active());
		loadedAt = Instant.now();
	}
}
