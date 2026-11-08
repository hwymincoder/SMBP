package com.hwymin.post.api.controller;

import com.hwymin.post.api.dto.PostResponse;
import com.hwymin.post.application.exception.ServiceException;
import com.hwymin.post.application.usecase.InternalPostsUseCase;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/internal/posts")
class InternalPostController {

	static final int MAX_CANDIDATES = 100;
	static final int MAX_BATCH = 200;

	record Candidate(UUID postId, Instant createdAt) {
	}

	record CandidatesResponse(List<Candidate> candidates) {
	}

	record BatchRequest(List<UUID> postIds) {
	}

	record BatchResponse(List<PostResponse> posts) {
	}

	private final InternalPostsUseCase posts;

	InternalPostController(InternalPostsUseCase posts) {
		this.posts = posts;
	}

	@GetMapping("/backfill/candidates")
	CandidatesResponse candidates(@RequestParam UUID authorId, @RequestParam(defaultValue = "30") int sinceDays,
			@RequestParam(defaultValue = "50") int limit) {
		if (limit < 1 || limit > MAX_CANDIDATES) {
			throw ServiceException.badRequest("limit must be between 1 and " + MAX_CANDIDATES);
		}
		if (sinceDays < 1) {
			throw ServiceException.badRequest("sinceDays must be positive");
		}
		return new CandidatesResponse(posts.candidates(authorId, sinceDays, limit).stream()
				.map(p -> new Candidate(p.getId(), p.getCreatedAt())).toList());
	}

	@PostMapping("/batch")
	BatchResponse batch(@RequestBody BatchRequest request) {
		if (request.postIds() == null || request.postIds().size() > MAX_BATCH) {
			throw ServiceException.badRequest("postIds is required, at most " + MAX_BATCH);
		}
		return new BatchResponse(posts.batch(request.postIds()).stream().map(PostResponse::of).toList());
	}

	@GetMapping("/{postId}")
	InternalPostsUseCase.PostAccessInfo access(@PathVariable UUID postId,
			@RequestParam(required = false) UUID viewerId) {
		return posts.accessInfo(postId, viewerId).orElseThrow(ServiceException::postNotFound);
	}
}
