package com.hwymin.post.api.controller;

import com.hwymin.post.api.dto.CreateStoryRequest;
import com.hwymin.post.api.dto.StoryResponse;
import com.hwymin.post.application.usecase.StoryUseCase;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/stories")
class StoryController {

		private final StoryUseCase stories;

		StoryController(StoryUseCase stories) {
			this.stories = stories;
		}

		@PostMapping
		@ResponseStatus(HttpStatus.CREATED)
		StoryResponse create(@AuthenticationPrincipal Jwt jwt, @RequestBody CreateStoryRequest request) {
			return StoryResponse.of(stories.create(CurrentUser.of(jwt), request.caption(), request.mediaId(),
					request.visibility()));
		}

		@GetMapping
		List<StoryResponse> active(@AuthenticationPrincipal Jwt jwt) {
			return stories.activeForViewer(CurrentUser.of(jwt)).stream().map(StoryResponse::of).toList();
		}

		@DeleteMapping("/{storyId}")
		@ResponseStatus(HttpStatus.NO_CONTENT)
		void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID storyId) {
			stories.delete(storyId, CurrentUser.of(jwt));
		}
}
