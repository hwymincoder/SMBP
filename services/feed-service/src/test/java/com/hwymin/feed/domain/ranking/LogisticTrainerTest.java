package com.hwymin.feed.domain.ranking;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.assertj.core.api.Assertions.assertThat;

class LogisticTrainerTest {

	@Test
	void learnsWhichFeatureDrivesEngagement() {
		Random random = new Random(5);
		List<LogisticTrainer.Sample> samples = new ArrayList<>();
		for (int i = 0; i < 600; i++) {
			double[] x = new double[Feature.COUNT];
			for (int f = 0; f < x.length; f++) {
				x[f] = random.nextDouble();
			}
			double z = -2 + 6 * x[Feature.HAS_MEDIA.ordinal()] - 3 * x[Feature.AFFINITY.ordinal()];
			samples.add(new LogisticTrainer.Sample(x, random.nextDouble() < HeadModel.sigmoid(z)));
		}
		LogisticTrainer.Result result = LogisticTrainer.train(samples, ModelPriors.of(Head.REACT), 1).orElseThrow();
		assertThat(result.auc()).isGreaterThan(0.8);
		HeadModel prior = ModelPriors.of(Head.REACT);
		assertThat(result.weights()[Feature.HAS_MEDIA.ordinal()]).isGreaterThan(prior.weight(Feature.HAS_MEDIA));
		assertThat(result.weights()[Feature.AFFINITY.ordinal()]).isLessThan(prior.weight(Feature.AFFINITY));
		assertThat(result.samples()).isEqualTo(600);
	}

	@Test
	void refusesToTrainOnTooFewExamples() {
		List<LogisticTrainer.Sample> samples = new ArrayList<>();
		for (int i = 0; i < 50; i++) {
			samples.add(new LogisticTrainer.Sample(new double[Feature.COUNT], i < 3));
		}
		assertThat(LogisticTrainer.train(samples, ModelPriors.of(Head.COMMENT), 1)).isEmpty();
	}

	@Test
	void aucHandlesTiesAndPerfectSeparation() {
		assertThat(LogisticTrainer.auc(new double[] { 0.1, 0.2, 0.8, 0.9 }, new boolean[] { false, false, true, true }))
				.isEqualTo(1.0);
		assertThat(LogisticTrainer.auc(new double[] { 0.5, 0.5 }, new boolean[] { false, true })).isEqualTo(0.5);
	}
}
