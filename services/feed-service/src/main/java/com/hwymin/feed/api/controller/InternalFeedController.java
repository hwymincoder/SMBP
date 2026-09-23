package com.hwymin.feed.api.controller;

import com.hwymin.feed.api.dto.BulkInsertRequest;
import com.hwymin.feed.api.dto.BulkInsertResponse;
import com.hwymin.feed.api.dto.ConfirmRequest;
import com.hwymin.feed.api.dto.DeleteResponse;
import com.hwymin.feed.api.dto.Problem;
import com.hwymin.feed.application.command.BulkInsertFeedCommand;
import com.hwymin.feed.application.usecase.BackfillFeedUseCase;
import com.hwymin.feed.domain.repository.FeedBackfillRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** API nội bộ cho workflow-orchestrator, không phải API cho client. */
@RestController
@RequestMapping("/internal/feed")
class InternalFeedController {

	private final BackfillFeedUseCase backfill;

	InternalFeedController(BackfillFeedUseCase backfill) {
		this.backfill = backfill;
	}

	@PostMapping("/bulk-insert")
	BulkInsertResponse bulkInsert(@RequestBody BulkInsertRequest request) {
		if (request.userId() == null || request.authorId() == null || request.postIds() == null
				|| request.workflowKey() == null) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "userId, authorId, postIds, workflowKey are required");
		}
		FeedBackfillRepository.InsertResult result = backfill.bulkInsert(new BulkInsertFeedCommand(request.userId(),
				request.authorId(), request.postIds(), request.workflowKey()));
		return new BulkInsertResponse(result.inserted(), result.skipped());
	}

	/**
	 * Kiểm tra nghiệp vụ SAU khi đã chèn: người dùng có bị khoá không. Tách khỏi bulk-insert có chủ đích: lỗi nghiệp vụ
	 * chỉ có ý nghĩa với compensation khi đã có thứ gì đó để hoàn tác, và BPMN chỉ compensate activity đã hoàn tất.
	 * Trả 409 chứ không phải 5xx hay 400: quy tắc nghiệp vụ từ chối (không phải sự cố tạm, cũng không phải bug), nên
	 * bên gọi phải chuyển thành lỗi BPMN để kích hoạt compensation, chứ không retry.
	 */
	@PostMapping("/backfill/confirm")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void confirm(@RequestBody ConfirmRequest request) {
		if (request.userId() == null || request.workflowKey() == null) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "userId and workflowKey are required");
		}
		backfill.confirm(request.userId());
	}

	@DeleteMapping("/entries")
	DeleteResponse deleteEntries(@RequestParam long workflowKey) {
		return new DeleteResponse(backfill.deleteCreatedBy(workflowKey));
	}

	@ExceptionHandler(BackfillFeedUseCase.UserBlockedException.class)
	ResponseEntity<Problem> userBlocked(BackfillFeedUseCase.UserBlockedException ex) {
		return ResponseEntity.status(HttpStatus.CONFLICT).body(new Problem("USER_BLOCKED", ex.getMessage()));
	}
}
