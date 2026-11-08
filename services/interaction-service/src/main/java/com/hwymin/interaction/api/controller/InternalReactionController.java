package com.hwymin.interaction.api.controller;

import com.hwymin.interaction.api.dto.SummaryRequest;
import com.hwymin.interaction.application.usecase.ReadReactionsUseCase;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/internal/reactions")
class InternalReactionController {

	private final ReadReactionsUseCase read;

	InternalReactionController(ReadReactionsUseCase read) {
		this.read = read;
	}

	@PostMapping("/summary")
	List<ReadReactionsUseCase.TargetSummary> summary(@RequestBody SummaryRequest request) {
		return read.summary(RequestParser.targets(request.targets()), request.viewerId());
	}

	@GetMapping("/affinity")
	Map<String, Long> affinity(@RequestParam UUID userId, @RequestParam UUID authorId,
			@RequestParam(defaultValue = "90") int days) {
		return Map.of("count", read.affinity(userId, authorId, days));
	}
}
