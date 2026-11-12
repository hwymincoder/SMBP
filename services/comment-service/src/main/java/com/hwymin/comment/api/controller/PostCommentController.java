package com.hwymin.comment.api.controller;

import com.hwymin.comment.api.dto.CommentCountResponse;
import com.hwymin.comment.api.dto.CommentPageResponse;
import com.hwymin.comment.api.dto.CommentResponse;
import com.hwymin.comment.api.dto.CreateCommentRequest;
import com.hwymin.comment.application.usecase.CountCommentsUseCase;
import com.hwymin.comment.application.usecase.CreateCommentUseCase;
import com.hwymin.comment.application.usecase.ListCommentsUseCase;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** Bình luận theo bài viết: C-01, C-03, C-07. Cần header Authorization: Bearer &lt;access token&gt;. */
@RestController
@RequestMapping("/api/v1/posts/{postId}/comments")
class PostCommentController {

	private final CreateCommentUseCase createComment;
	private final ListCommentsUseCase listComments;
	private final CountCommentsUseCase countComments;

	PostCommentController(CreateCommentUseCase createComment, ListCommentsUseCase listComments,
			CountCommentsUseCase countComments) {
		this.createComment = createComment;
		this.listComments = listComments;
		this.countComments = countComments;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	CommentResponse create(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID postId,
			@RequestBody CreateCommentRequest request) {
		UUID authorId = RequestMapper.currentUser(jwt);
		return CommentResponse.of(createComment.create(postId, RequestMapper.toCommand(authorId, request)));
	}

	@GetMapping
	CommentPageResponse list(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID postId,
			@RequestParam(required = false) String cursor,
			@RequestParam(defaultValue = "" + RequestMapper.DEFAULT_LIMIT) int limit) {
		RequestMapper.requireLimit(limit);
		return CommentPageResponse.of(
				listComments.list(postId, RequestMapper.currentUser(jwt), blankToNull(cursor), limit));
	}

	@GetMapping("/count")
	CommentCountResponse count(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID postId) {
		return new CommentCountResponse(postId, countComments.count(postId, RequestMapper.currentUser(jwt)));
	}

	private static String blankToNull(String value) {
		return value == null || value.isBlank() ? null : value;
	}
}
