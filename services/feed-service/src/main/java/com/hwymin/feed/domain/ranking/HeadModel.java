package com.hwymin.feed.domain.ranking;

import java.util.Arrays;

public record HeadModel(double bias, double[] weights, int version) {

	public HeadModel {
		if (weights.length != Feature.COUNT) {
			throw new IllegalArgumentException("expected " + Feature.COUNT + " weights");
		}
		weights = weights.clone();
	}

	public double weight(Feature feature) {
		return weights[feature.ordinal()];
	}

	public double logit(double[] x) {
		double z = bias;
		for (int i = 0; i < weights.length; i++) {
			z += weights[i] * x[i];
		}
		return z;
	}

	public double probability(double[] x) {
		return sigmoid(logit(x));
	}

	public static double sigmoid(double z) {
		return 1 / (1 + Math.exp(-z));
	}

	@Override
	public double[] weights() {
		return weights.clone();
	}

	@Override
	public boolean equals(Object other) {
		return other instanceof HeadModel h && h.bias == bias && h.version == version
				&& Arrays.equals(h.weights, weights);
	}

	@Override
	public int hashCode() {
		return 31 * Arrays.hashCode(weights) + Double.hashCode(bias) + version;
	}

	@Override
	public String toString() {
		return "HeadModel[bias=" + bias + ", version=" + version + ", weights=" + Arrays.toString(weights) + "]";
	}
}
