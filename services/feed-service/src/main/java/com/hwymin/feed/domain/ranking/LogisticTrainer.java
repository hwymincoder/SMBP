package com.hwymin.feed.domain.ranking;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Random;

public final class LogisticTrainer {

	public static final int MIN_POSITIVES = 5;
	public static final int MIN_NEGATIVES = 20;
	public static final double MIN_AUC = 0.5;
	static final double LEARNING_RATE = 0.05;
	static final double BETA1 = 0.9;
	static final double BETA2 = 0.999;
	static final double PRIOR_PRECISION = 1.0;
	static final int EPOCHS = 600;
	static final double TEST_SHARE = 0.2;

	public record Sample(double[] x, boolean label) {
	}

	public record Result(double bias, double[] weights, int samples, int positives, double logloss, double auc) {
	}

	private LogisticTrainer() {
	}

	public static Optional<Result> train(List<Sample> samples, HeadModel prior, long seed) {
		int positives = (int) samples.stream().filter(Sample::label).count();
		if (positives < MIN_POSITIVES || samples.size() - positives < MIN_NEGATIVES) {
			return Optional.empty();
		}
		List<Sample> shuffled = new ArrayList<>(samples);
		Collections.shuffle(shuffled, new Random(seed));
		int testSize = (int) Math.round(shuffled.size() * TEST_SHARE);
		List<Sample> test = shuffled.subList(0, testSize);
		List<Sample> train = shuffled.subList(testSize, shuffled.size());
		if (!hasBothClasses(test)) {
			test = shuffled;
			train = shuffled;
		}
		double[] priorWeights = prior.weights();
		int dims = priorWeights.length + 1;
		double[] theta = new double[dims];
		theta[0] = prior.bias();
		System.arraycopy(priorWeights, 0, theta, 1, priorWeights.length);
		double[] m = new double[dims];
		double[] v = new double[dims];
		double n = train.size();
		for (int epoch = 1; epoch <= EPOCHS; epoch++) {
			double[] g = new double[dims];
			for (Sample s : train) {
				double error = HeadModel.sigmoid(logit(theta, s.x())) - (s.label() ? 1 : 0);
				g[0] += error;
				for (int i = 0; i < priorWeights.length; i++) {
					g[i + 1] += error * s.x()[i];
				}
			}
			for (int i = 0; i < dims; i++) {
				double gi = g[i] / n + (i == 0 ? 0 : PRIOR_PRECISION * (theta[i] - priorWeights[i - 1]) / n);
				m[i] = BETA1 * m[i] + (1 - BETA1) * gi;
				v[i] = BETA2 * v[i] + (1 - BETA2) * gi * gi;
				double mHat = m[i] / (1 - Math.pow(BETA1, epoch));
				double vHat = v[i] / (1 - Math.pow(BETA2, epoch));
				theta[i] -= LEARNING_RATE * mHat / (Math.sqrt(vHat) + 1e-8);
			}
		}
		double b = theta[0];
		double[] w = new double[priorWeights.length];
		System.arraycopy(theta, 1, w, 0, w.length);
		double[] scores = new double[test.size()];
		boolean[] labels = new boolean[test.size()];
		double loss = 0;
		for (int i = 0; i < test.size(); i++) {
			double p = HeadModel.sigmoid(logit(theta, test.get(i).x()));
			scores[i] = p;
			labels[i] = test.get(i).label();
			double clipped = Math.min(1 - 1e-9, Math.max(1e-9, p));
			loss -= labels[i] ? Math.log(clipped) : Math.log(1 - clipped);
		}
		return Optional.of(new Result(b, w, samples.size(), positives, loss / test.size(), auc(scores, labels)));
	}

	public static double auc(double[] scores, boolean[] labels) {
		Integer[] order = new Integer[scores.length];
		for (int i = 0; i < order.length; i++) {
			order[i] = i;
		}
		Arrays.sort(order, (a, c) -> Double.compare(scores[a], scores[c]));
		double rankSum = 0;
		long pos = 0;
		int i = 0;
		while (i < order.length) {
			int j = i;
			while (j + 1 < order.length && scores[order[j + 1]] == scores[order[i]]) {
				j++;
			}
			double rank = (i + j) / 2.0 + 1;
			for (int k = i; k <= j; k++) {
				if (labels[order[k]]) {
					rankSum += rank;
					pos++;
				}
			}
			i = j + 1;
		}
		long neg = scores.length - pos;
		if (pos == 0 || neg == 0) {
			return 0.5;
		}
		return (rankSum - pos * (pos + 1) / 2.0) / (pos * (double) neg);
	}

	private static boolean hasBothClasses(List<Sample> samples) {
		boolean pos = false;
		boolean neg = false;
		for (Sample s : samples) {
			pos |= s.label();
			neg |= !s.label();
		}
		return pos && neg;
	}

	private static double logit(double[] theta, double[] x) {
		double z = theta[0];
		for (int i = 0; i < x.length; i++) {
			z += theta[i + 1] * x[i];
		}
		return z;
	}
}
