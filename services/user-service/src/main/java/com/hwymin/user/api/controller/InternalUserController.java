package com.hwymin.user.api.controller;

import com.hwymin.user.api.dto.PublicProfileResponse;
import com.hwymin.user.application.usecase.InternalProfilesUseCase;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/internal/users")
class InternalUserController {

	record ProfilesRequest(List<UUID> userIds) {
	}

	private final InternalProfilesUseCase profiles;

	InternalUserController(InternalProfilesUseCase profiles) {
		this.profiles = profiles;
	}

	@PostMapping("/profiles")
	Map<String, List<PublicProfileResponse>> profiles(@RequestBody ProfilesRequest request) {
		return Map.of("profiles", profiles.profiles(request.userIds()).stream().map(PublicProfileResponse::of).toList());
	}
}
