package com.hwymin.feed.domain.ranking;

import java.util.ArrayList;
import java.util.List;

public final class Reasons {

	static final int MAX_REASONS = 3;

	private Reasons() {
	}

	public static List<Reason> of(CandidateSignals c, double[] x) {
		List<Reason> reasons = new ArrayList<>();
		if (c.source() == Source.SELF) {
			reasons.add(Reason.of(Reason.OWN_POST));
		}
		if (c.bumped()) {
			reasons.add(Reason.of(Reason.NEW_ACTIVITY));
		}
		if (c.friendsEngaged() > 0) {
			reasons.add(new Reason(Reason.FRIENDS_ENGAGED, c.friendsEngaged()));
		}
		if (c.relationship().friend() && x[Feature.AFFINITY.ordinal()] >= 0.3) {
			reasons.add(Reason.of(Reason.CLOSE_FRIEND));
		}
		if (c.source() == Source.SUGGESTED && c.relationship().mutualFriends() > 0) {
			reasons.add(new Reason(Reason.MUTUAL_FRIENDS, c.relationship().mutualFriends()));
		}
		if (c.format() != PostFormat.TEXT && c.formatEngageRate() >= 0.3) {
			reasons.add(Reason.of(Reason.FORMAT_PREFERENCE));
		}
		if (x[Feature.VELOCITY.ordinal()] >= 0.4) {
			reasons.add(Reason.of(Reason.TRENDING));
		}
		else if (c.reactions() + c.comments() >= 10) {
			reasons.add(new Reason(Reason.POPULAR, c.reactions() + c.comments()));
		}
		if (c.source() == Source.FRIEND && x[Feature.RECENCY.ordinal()] >= 0.85) {
			reasons.add(Reason.of(Reason.RECENT));
		}
		if (reasons.isEmpty()) {
			reasons.add(Reason.of(c.source() == Source.SUGGESTED ? Reason.SUGGESTED : Reason.FRIEND_POST));
		}
		if (c.source() == Source.SUGGESTED && reasons.stream().noneMatch(r -> r.code().equals(Reason.SUGGESTED))) {
			reasons.addFirst(Reason.of(Reason.SUGGESTED));
		}
		return List.copyOf(reasons.subList(0, Math.min(MAX_REASONS, reasons.size())));
	}
}
