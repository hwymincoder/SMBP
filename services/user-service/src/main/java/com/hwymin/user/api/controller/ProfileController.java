package com.hwymin.user.api.controller;

import com.hwymin.user.api.dto.MyProfileResponse;
import com.hwymin.user.api.dto.PublicProfileResponse;
import com.hwymin.user.api.dto.UpdateProfileRequest;
import com.hwymin.user.application.token.TokenService;
import com.hwymin.user.application.usecase.GetProfileUseCase;
import com.hwymin.user.application.usecase.SearchUsersUseCase;
import com.hwymin.user.application.usecase.UpdateProfileUseCase;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/** Hồ sơ người dùng. Mọi endpoint ở đây cần header Authorization: Bearer &lt;access token&gt;. */
@RestController
@RequestMapping("/users")
class ProfileController {

	private static final int MAX_QUERY_LENGTH = 100;
	private static final int MAX_LIMIT = 50;

	private final TokenService tokens;
	private final GetProfileUseCase getProfile;
	private final UpdateProfileUseCase updateProfile;
	private final SearchUsersUseCase searchUsers;

	ProfileController(TokenService tokens, GetProfileUseCase getProfile, UpdateProfileUseCase updateProfile,
			SearchUsersUseCase searchUsers) {
		this.tokens = tokens;
		this.getProfile = getProfile;
		this.updateProfile = updateProfile;
		this.searchUsers = searchUsers;
	}

	@GetMapping("/me")
	MyProfileResponse me(@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
		return MyProfileResponse.of(getProfile.own(currentUser(authorization)));
	}

	@PatchMapping("/me")
	MyProfileResponse updateMe(@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
			@RequestBody UpdateProfileRequest request) {
		UUID userId = currentUser(authorization);
		RequestValidator.optionalDisplayName(request.displayName());
		RequestValidator.optionalBio(request.bio());
		RequestValidator.optionalAvatarUrl(request.avatarUrl());
		String displayName = request.displayName() == null ? null : request.displayName().trim();
		return MyProfileResponse.of(updateProfile.update(userId, displayName, request.bio(), request.avatarUrl()));
	}

	// "/search" là đường dẫn cố định nên Spring ưu tiên nó hơn "/{userId}".
	@GetMapping("/search")
	List<PublicProfileResponse> search(
			@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
			@RequestParam(required = false) String q, @RequestParam(defaultValue = "20") int limit) {
		currentUser(authorization);
		if (q == null || q.isBlank() || q.trim().length() > MAX_QUERY_LENGTH) {
			throw RequestValidator.badRequest("q must be 1-" + MAX_QUERY_LENGTH + " characters");
		}
		if (limit < 1 || limit > MAX_LIMIT) {
			throw RequestValidator.badRequest("limit must be between 1 and " + MAX_LIMIT);
		}
		return searchUsers.search(q, limit).stream().map(PublicProfileResponse::of).toList();
	}

	@GetMapping("/{userId}")
	PublicProfileResponse profile(
			@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
			@PathVariable UUID userId) {
		currentUser(authorization);
		return PublicProfileResponse.of(getProfile.other(userId));
	}

	private UUID currentUser(String authorization) {
		return tokens.verifyAccessToken(RequestValidator.bearerToken(authorization));
	}
}
