package com.hwymin.feed.domain.ranking;

import java.util.EnumMap;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public final class PredictionModel {

	private final EnumMap<Head, HeadModel> heads;

	private PredictionModel(EnumMap<Head, HeadModel> heads) {
		this.heads = heads;
	}

	public static PredictionModel priors() {
		return withLearned(Map.of());
	}

	public static PredictionModel withLearned(Map<Head, HeadModel> learned) {
		EnumMap<Head, HeadModel> heads = new EnumMap<>(Head.class);
		for (Head head : Head.values()) {
			heads.put(head, learned.getOrDefault(head, ModelPriors.of(head)));
		}
		return new PredictionModel(heads);
	}

	public HeadModel head(Head head) {
		return heads.get(head);
	}

	public EnumMap<Head, Double> predict(double[] x) {
		EnumMap<Head, Double> p = new EnumMap<>(Head.class);
		heads.forEach((head, model) -> p.put(head, model.probability(x)));
		return p;
	}

	public String version() {
		return Stream.of(Head.values()).map(h -> h.name().charAt(0) + String.valueOf(heads.get(h).version()))
				.collect(Collectors.joining("-"));
	}
}
