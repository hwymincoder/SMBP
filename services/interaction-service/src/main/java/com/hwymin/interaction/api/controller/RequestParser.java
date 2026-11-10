package com.hwymin.interaction.api.controller;

import com.hwymin.interaction.api.dto.TargetRef;
import com.hwymin.interaction.application.exception.ServiceException;
import com.hwymin.interaction.application.usecase.ReadReactionsUseCase;
import com.hwymin.interaction.domain.entity.ReactionType;
import com.hwymin.interaction.domain.entity.TargetType;

import java.util.List;

final class RequestParser {

	static final int MAX_TARGETS = 100;

	private RequestParser() {
	}

	static TargetType targetType(String value) {
		try {
			return TargetType.valueOf(String.valueOf(value).toUpperCase());
		}
		catch (IllegalArgumentException ex) {
			throw ServiceException.badRequest("targetType must be POST or COMMENT");
		}
	}

	static ReactionType reactionType(String value) {
		try {
			return ReactionType.valueOf(String.valueOf(value).toUpperCase());
		}
		catch (IllegalArgumentException ex) {
			throw ServiceException.badRequest("reactionType must be LIKE, LOVE, HAHA, WOW, SAD or ANGRY");
		}
	}

	static List<ReadReactionsUseCase.Target> targets(List<TargetRef> targets) {
		if (targets == null || targets.size() > MAX_TARGETS) {
			throw ServiceException.badRequest("targets is required, at most " + MAX_TARGETS);
		}
		return targets.stream().map(t -> {
			if (t == null || t.targetId() == null) {
				throw ServiceException.badRequest("targetId is required");
			}
			return new ReadReactionsUseCase.Target(targetType(t.targetType()), t.targetId());
		}).distinct().toList();
	}
}
