package com.hwymin.friend.api.controller;

import com.hwymin.friend.api.dto.CreateFriendshipRequest;
import com.hwymin.friend.api.dto.CreateFriendshipResponse;
import com.hwymin.friend.application.usecase.CreateFriendshipUseCase;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

// Path "/friends" (không phải "/friendships"): khớp quy ước gateway = số nhiều của TÊN SERVICE (post-service -> /posts
// khớp sẵn PostController), để route không cần path-rewrite. "Friendship" vẫn là tên entity/payload/topic bên trong.
@RestController
@RequestMapping("/friends")
class FriendController {

	private final CreateFriendshipUseCase createFriendship;

	FriendController(CreateFriendshipUseCase createFriendship) {
		this.createFriendship = createFriendship;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	CreateFriendshipResponse create(@RequestBody CreateFriendshipRequest request) {
		if (request.userId() == null || request.friendId() == null) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "userId and friendId are required");
		}
		// Kiểm tra đầu vào (không cho tự kết bạn với chính mình) - lỗi của người gọi, để ở tầng API, không đưa
		// ResponseStatusException (khái niệm HTTP) xuống use case.
		if (request.userId().equals(request.friendId())) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "userId and friendId must be different");
		}
		return new CreateFriendshipResponse(createFriendship.create(request.userId(), request.friendId()));
	}
}
