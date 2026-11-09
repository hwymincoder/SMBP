package com.hwymin.feed.api.controller;

import com.hwymin.feed.api.dto.BulkInsertResponse;
import com.hwymin.feed.api.dto.ConfirmRequest;
import com.hwymin.feed.api.dto.DeleteResponse;
import com.hwymin.feed.api.dto.Problem;
import com.hwymin.feed.api.dto.RankInsertRequest;
import com.hwymin.feed.application.command.RankInsertCommand;
import com.hwymin.feed.application.usecase.BackfillFeedUseCase;
import com.hwymin.feed.application.usecase.RankingModelQuery;
import com.hwymin.feed.application.usecase.TrainRankingModelUseCase;
import com.hwymin.feed.domain.ranking.RankingPolicy;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/internal/feed")
class InternalFeedController {

	private final BackfillFeedUseCase backfill;
	private final RankingModelQuery models;
	private final TrainRankingModelUseCase training;

	InternalFeedController(BackfillFeedUseCase backfill, RankingModelQuery models, TrainRankingModelUseCase training) {
		this.backfill = backfill;
		this.models = models;
		this.training = training;
	}

	@GetMapping("/ranking-model")
	RankingModelQuery.Overview rankingModel(@RequestParam(defaultValue = "20") int history) {
		return models.overview(Math.max(1, Math.min(history, 200)));
	}

	@PostMapping("/ranking-model/train")
	List<TrainRankingModelUseCase.HeadResult> train() {
		return training.train();
	}

	@PostMapping("/backfill/rank-insert")
	BulkInsertResponse rankInsert(@RequestBody RankInsertRequest request) {
		if (request.triggerEventId() == null || request.userAId() == null || request.userBId() == null
				|| request.workflowKey() == null || request.rankedAt() == null || request.directions() == null) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"triggerEventId, userAId, userBId, workflowKey, rankedAt, directions are required");
		}
		BackfillFeedUseCase.InsertResult result = backfill.rankInsert(new RankInsertCommand(request.friendshipId(),
				request.triggerEventId(), request.userAId(), request.userBId(), request.workflowKey(), request.rankedAt(),
				request.mutualFriends(),
				request.directions().stream()
						.map(d -> new RankInsertCommand.Direction(d.userId(), d.authorId(), d.reactionAffinity(),
								d.commentAffinity(),
								d.candidates().stream().map(c -> new RankingPolicy.Candidate(c.postId(), c.createdAt(),
										c.reactions(), c.comments())).toList()))
						.toList()));
		return new BulkInsertResponse(result.inserted(), result.skipped());
	}

	@PostMapping("/backfill/confirm")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void confirm(@RequestBody ConfirmRequest request) {
		if (request.userAId() == null || request.userBId() == null || request.workflowKey() == null) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "userAId, userBId and workflowKey are required");
		}
		backfill.confirm(request.userAId(), request.userBId(), request.workflowKey());
	}

	@DeleteMapping("/entries")
	DeleteResponse deleteEntries(@RequestParam long workflowKey) {
		return new DeleteResponse(backfill.compensate(workflowKey));
	}

	@ExceptionHandler(BackfillFeedUseCase.UserBlockedException.class)
	ResponseEntity<Problem> userBlocked(BackfillFeedUseCase.UserBlockedException ex) {
		return ResponseEntity.status(HttpStatus.CONFLICT).body(new Problem("USER_BLOCKED", ex.getMessage()));
	}
}
