package com.hwymin.post.api.controller;

import com.hwymin.post.api.dto.CreatePostRequest;
import com.hwymin.post.api.dto.PostPageResponse;
import com.hwymin.post.api.dto.PostResponse;
import com.hwymin.post.api.dto.UpdatePostRequest;
import com.hwymin.post.application.usecase.CreatePostUseCase;
import com.hwymin.post.application.usecase.DeletePostUseCase;
import com.hwymin.post.application.usecase.ReadPostsUseCase;
import com.hwymin.post.application.usecase.UpdatePostUseCase;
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
@RequestMapping("/api/v1/posts")
class PostController {

		private final CreatePostUseCase createPost;
		private final UpdatePostUseCase updatePost;
		private final DeletePostUseCase deletePost;
		private final ReadPostsUseCase readPosts;

		PostController(CreatePostUseCase createPost, UpdatePostUseCase updatePost, DeletePostUseCase deletePost,
				ReadPostsUseCase readPosts) {
			this.createPost = createPost;
			this.updatePost = updatePost;
			this.deletePost = deletePost;
			this.readPosts = readPosts;
		}

		@PostMapping
		@ResponseStatus(HttpStatus.CREATED)
		PostResponse create(@AuthenticationPrincipal Jwt jwt, @RequestBody CreatePostRequest request) {
			return PostResponse.of(createPost.create(CurrentUser.of(jwt), request.content(), request.visibility(),
					request.mediaIds()));
		}

		@GetMapping
		PostPageResponse byAuthor(@AuthenticationPrincipal Jwt jwt, @RequestParam UUID authorId,
				@RequestParam(required = false) String cursor, @RequestParam(defaultValue = "20") int limit) {
			CurrentUser.requireLimit(limit);
			return PostPageResponse
					.of(readPosts.byAuthor(authorId, CurrentUser.of(jwt), CurrentUser.blankToNull(cursor), limit));
		}

		@GetMapping("/feed")
		PostPageResponse fallbackFeed(@AuthenticationPrincipal Jwt jwt, @RequestParam(required = false) String cursor,
				@RequestParam(defaultValue = "20") int limit) {
			CurrentUser.requireLimit(limit);
			return PostPageResponse.of(readPosts.friendsFeed(CurrentUser.of(jwt), CurrentUser.blankToNull(cursor), limit));
		}

		@GetMapping("/{postId}")
		PostResponse detail(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID postId) {
			return PostResponse.of(readPosts.detail(postId, CurrentUser.of(jwt)));
		}

		@PutMapping("/{postId}")
		PostResponse update(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID postId,
				@RequestBody UpdatePostRequest request) {
			return PostResponse.of(updatePost.update(postId, CurrentUser.of(jwt), request.content(), request.visibility(),
					request.mediaIds()));
		}

		@DeleteMapping("/{postId}")
		@ResponseStatus(HttpStatus.NO_CONTENT)
		void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID postId) {
			deletePost.delete(postId, CurrentUser.of(jwt));
		}
}
