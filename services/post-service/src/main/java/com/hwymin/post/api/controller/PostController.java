package com.hwymin.post.api.controller;

import com.hwymin.post.api.dto.CreatePostRequest;
import com.hwymin.post.api.dto.CreatePostResponse;
import com.hwymin.post.application.usecase.CreatePostUseCase;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/posts")
class PostController {

	private final CreatePostUseCase createPost;

	PostController(CreatePostUseCase createPost) {
		this.createPost = createPost;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	CreatePostResponse create(@RequestBody CreatePostRequest request) {
		return new CreatePostResponse(createPost.create(request.authorId(), request.content()));
	}
}
