package com.hwymin.comment.api.controller;

import com.hwymin.comment.application.usecase.InternalCommentsUseCase;
import com.hwymin.comment.domain.entity.Comment;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/internal/comments")
class InternalCommentController {

	record CommentInfo(UUID commentId, UUID postId, UUID authorId) {
	}

	record CountsRequest(List<UUID> postIds) {
	}

	private final InternalCommentsUseCase comments;

	InternalCommentController(InternalCommentsUseCase comments) {
		this.comments = comments;
	}

	@GetMapping("/{commentId}")
	CommentInfo comment(@PathVariable UUID commentId) {
		Comment comment = comments.activeComment(commentId);
		return new CommentInfo(comment.getId(), comment.getPostId(), comment.getAuthorId());
	}

	@PostMapping("/counts")
	Map<String, Map<UUID, Integer>> counts(@RequestBody CountsRequest request) {
		return Map.of("counts", comments.counts(request.postIds()));
	}

	@GetMapping("/affinity")
	Map<String, Long> affinity(@RequestParam UUID userId, @RequestParam UUID authorId,
			@RequestParam(defaultValue = "90") int days) {
		return Map.of("count", comments.affinity(userId, authorId, days));
	}
}
