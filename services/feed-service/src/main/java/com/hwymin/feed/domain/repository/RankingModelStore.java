package com.hwymin.feed.domain.repository;

import com.hwymin.feed.domain.ranking.Head;
import com.hwymin.feed.domain.ranking.HeadModel;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public interface RankingModelStore {

	record ModelRecord(Head head, int version, double bias, Map<String, Double> weights, int samples, int positives,
			double logloss, double auc, Instant trainedAt, boolean active) {
	}

	Map<Head, HeadModel> active();

	List<ModelRecord> history(int limit);

	ModelRecord save(Head head, double bias, double[] weights, int samples, int positives, double logloss, double auc,
			boolean activate);
}
