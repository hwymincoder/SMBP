package com.hwymin.feed.domain.ranking;

import java.util.List;
import java.util.Map;

public record RankedPost(CandidateSignals signals, double[] features, Map<Head, Double> probabilities, double score,
		List<Reason> reasons, boolean explored) {

	public boolean inSeenTier() {
		return signals.seenBefore() && !signals.bumped() && score < ValueModel.OWN_POST_PIN;
	}

	public RankedPost explore() {
		return new RankedPost(signals, features, probabilities, score, reasons, true);
	}
}
