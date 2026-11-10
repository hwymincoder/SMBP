package com.hwymin.feed.infrastructure.scheduling;

import com.hwymin.feed.application.usecase.PostStatsSyncUseCase;
import com.hwymin.feed.application.usecase.TrainRankingModelUseCase;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
class RankingJobs {

	private static final Logger log = LoggerFactory.getLogger(RankingJobs.class);

	private final PostStatsSyncUseCase sync;
	private final TrainRankingModelUseCase training;

	RankingJobs(PostStatsSyncUseCase sync, TrainRankingModelUseCase training) {
		this.sync = sync;
		this.training = training;
	}

	@Scheduled(initialDelayString = "${feed.ranking.sync-initial-delay:PT30S}",
			fixedDelayString = "${feed.ranking.sync-interval:PT1M}")
	void syncPostStats() {
		try {
			int synced = sync.syncBatch();
			if (synced > 0) {
				log.info("Synced ranking stats for {} posts", synced);
			}
		}
		catch (RuntimeException ex) {
			log.warn("Post stats sync failed: {}", ex.toString());
		}
	}

	@Scheduled(initialDelayString = "${feed.ranking.train-initial-delay:PT2M}",
			fixedDelayString = "${feed.ranking.train-interval:PT15M}")
	void trainModel() {
		try {
			training.train().forEach(r -> log.info("Ranking head {}: samples={} positives={} trained={} activated={}",
					r.head(), r.samples(), r.positives(), r.trained(), r.activated()));
		}
		catch (RuntimeException ex) {
			log.warn("Ranking model training failed: {}", ex.toString());
		}
	}
}
