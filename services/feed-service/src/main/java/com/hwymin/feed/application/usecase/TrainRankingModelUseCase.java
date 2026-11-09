package com.hwymin.feed.application.usecase;

import com.hwymin.feed.domain.ranking.FeatureExtractor;
import com.hwymin.feed.domain.ranking.Head;
import com.hwymin.feed.domain.ranking.LogisticTrainer;
import com.hwymin.feed.domain.ranking.ModelPriors;
import com.hwymin.feed.domain.repository.ImpressionStore;
import com.hwymin.feed.domain.repository.RankingModelStore;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class TrainRankingModelUseCase {

	static final Duration WINDOW = Duration.ofDays(30);
	static final int MAX_SAMPLES = 20_000;
	static final long LONG_DWELL_MS = 4_000;
	static final long SEED = 42;

	public record HeadResult(Head head, int samples, int positives, boolean trained, boolean activated,
			RankingModelStore.ModelRecord model) {
	}

	private final ImpressionStore impressions;
	private final RankingModelStore models;
	private final RankingModelProvider provider;

	public TrainRankingModelUseCase(ImpressionStore impressions, RankingModelStore models,
			RankingModelProvider provider) {
		this.impressions = impressions;
		this.models = models;
		this.provider = provider;
	}

	@Transactional
	public List<HeadResult> train() {
		List<ImpressionStore.TrainingRow> rows = impressions.trainingSamples(Instant.now().minus(WINDOW), MAX_SAMPLES);
		List<HeadResult> results = new ArrayList<>();
		for (Head head : Head.values()) {
			List<LogisticTrainer.Sample> samples = rows.stream()
					.map(r -> new LogisticTrainer.Sample(FeatureExtractor.fromMap(r.features()), label(head, r)))
					.toList();
			int positives = (int) samples.stream().filter(LogisticTrainer.Sample::label).count();
			Optional<LogisticTrainer.Result> result = LogisticTrainer.train(samples, ModelPriors.of(head), SEED);
			if (result.isEmpty()) {
				results.add(new HeadResult(head, samples.size(), positives, false, false, null));
				continue;
			}
			LogisticTrainer.Result r = result.get();
			boolean activate = r.auc() >= LogisticTrainer.MIN_AUC;
			RankingModelStore.ModelRecord saved = models.save(head, r.bias(), r.weights(), r.samples(), r.positives(),
					r.logloss(), r.auc(), activate);
			results.add(new HeadResult(head, samples.size(), positives, true, activate, saved));
		}
		provider.refresh();
		return results;
	}

	static boolean label(Head head, ImpressionStore.TrainingRow row) {
		return switch (head) {
			case REACT -> row.reacted();
			case COMMENT -> row.commented();
			case DWELL -> row.dwellMs() >= LONG_DWELL_MS;
			case HIDE -> row.hidden();
		};
	}
}
