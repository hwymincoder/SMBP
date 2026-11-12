package com.hwymin.comment.api.controller;

import com.hwymin.comment.api.dto.CommentPageResponse;
import com.hwymin.comment.api.dto.CommentResponse;
import com.hwymin.comment.api.dto.CreateCommentRequest;
import com.hwymin.comment.api.dto.UpdateCommentRequest;
import com.hwymin.comment.application.command.EditCommentCommand;
import com.hwymin.comment.application.usecase.DeleteCommentUseCase;
import com.hwymin.comment.application.usecase.EditCommentUseCase;
import com.hwymin.comment.application.usecase.LocateCommentUseCase;
import com.hwymin.comment.application.usecase.ListRepliesUseCase;
import com.hwymin.comment.application.usecase.ReplyToCommentUseCase;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/comments/{commentId}")
class CommentController {

	record CommentLocation(UUID commentId, UUID postId) {
	}

	private final ReplyToCommentUseCase replyToComment;
	private final ListRepliesUseCase listReplies;
	private final EditCommentUseCase editComment;
	private final DeleteCommentUseCase deleteComment;
	private final LocateCommentUseCase locateComment;

	CommentController(ReplyToCommentUseCase replyToComment, ListRepliesUseCase listReplies,
			EditCommentUseCase editComment, DeleteCommentUseCase deleteComment, LocateCommentUseCase locateComment) {
		this.replyToComment = replyToComment;
		this.listReplies = listReplies;
		this.editComment = editComment;
		this.deleteComment = deleteComment;
		this.locateComment = locateComment;
	}

	@GetMapping
	CommentLocation location(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID commentId) {
		return new CommentLocation(commentId, locateComment.postOf(commentId, RequestMapper.currentUser(jwt)));
	}

	@PostMapping("/replies")
	@ResponseStatus(HttpStatus.CREATED)
	CommentResponse reply(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID commentId,
			@RequestBody CreateCommentRequest request) {
		UUID authorId = RequestMapper.currentUser(jwt);
		return CommentResponse.of(replyToComment.reply(commentId, RequestMapper.toCommand(authorId, request)));
	}

	@GetMapping("/replies")
	CommentPageResponse replies(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID commentId,
			@RequestParam(required = false) String cursor,
			@RequestParam(defaultValue = "" + RequestMapper.DEFAULT_LIMIT) int limit) {
		RequestMapper.requireLimit(limit);
		return CommentPageResponse.of(listReplies.list(commentId, RequestMapper.currentUser(jwt),
				cursor == null || cursor.isBlank() ? null : cursor, limit));
	}

	@PutMapping
	CommentResponse edit(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID commentId,
			@RequestBody UpdateCommentRequest request) {
		UUID editorId = RequestMapper.currentUser(jwt);
		return CommentResponse.of(editComment.edit(
				new EditCommentCommand(commentId, editorId, request.content(), request.mentionedUserIds())));
	}

	@DeleteMapping
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID commentId) {
		deleteComment.delete(commentId, RequestMapper.currentUser(jwt));
	}
}
