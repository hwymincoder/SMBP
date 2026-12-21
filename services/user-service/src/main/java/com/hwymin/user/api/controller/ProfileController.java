package com.hwymin.user.api.controller;

import com.hwymin.user.api.dto.MyProfileResponse;
import com.hwymin.user.api.dto.PublicProfileResponse;
import com.hwymin.user.api.dto.UpdateProfileRequest;
import com.hwymin.user.application.exception.UploadException;
import com.hwymin.user.application.token.TokenService;
import com.hwymin.user.application.usecase.GetProfileUseCase;
import com.hwymin.user.application.usecase.InternalProfilesUseCase;
import com.hwymin.user.application.usecase.SearchUsersUseCase;
import com.hwymin.user.application.usecase.UpdateProfileUseCase;
import com.hwymin.user.application.usecase.UploadAvatarUseCase;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/users")
class ProfileController {

	private static final int MAX_QUERY_LENGTH = 100;
	private static final int MAX_LIMIT = 50;
	private static final int MAX_PROFILES = 100;

	record ProfilesRequest(List<UUID> userIds) {
	}

	record ProfilesResponse(List<PublicProfileResponse> profiles) {
	}

	record SearchResponse(List<PublicProfileResponse> items, String nextCursor) {
	}

	private final TokenService tokens;
	private final GetProfileUseCase getProfile;
	private final UpdateProfileUseCase updateProfile;
	private final UploadAvatarUseCase uploadAvatar;
	private final SearchUsersUseCase searchUsers;
	private final InternalProfilesUseCase profiles;

	ProfileController(TokenService tokens, GetProfileUseCase getProfile, UpdateProfileUseCase updateProfile,
			UploadAvatarUseCase uploadAvatar, SearchUsersUseCase searchUsers, InternalProfilesUseCase profiles) {
		this.tokens = tokens;
		this.getProfile = getProfile;
		this.updateProfile = updateProfile;
		this.uploadAvatar = uploadAvatar;
		this.searchUsers = searchUsers;
		this.profiles = profiles;
	}

	@PostMapping("/profiles")
	ProfilesResponse profiles(@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
			@RequestBody ProfilesRequest request) {
		currentUser(authorization);
		RequestValidator.requireIdBatch(request.userIds(), MAX_PROFILES);
		return new ProfilesResponse(profiles.profiles(request.userIds()).stream().map(PublicProfileResponse::of).toList());
	}

	@GetMapping("/me")
	MyProfileResponse me(@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
		return MyProfileResponse.of(getProfile.own(currentUser(authorization)));
	}

	@PutMapping("/me/profile")
	MyProfileResponse updateProfile(
			@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
			@RequestBody UpdateProfileRequest request) {
		UUID userId = currentUser(authorization);
		RequestValidator.optionalDisplayName(request.displayName());
		RequestValidator.optionalBio(request.bio());
		String displayName = request.displayName() == null ? null : request.displayName().trim();
		return MyProfileResponse.of(updateProfile.update(userId, displayName, request.bio(), null));
	}

	@PostMapping(path = "/me/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	MyProfileResponse uploadAvatar(
			@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
			@RequestParam("file") MultipartFile file) {
		UUID userId = currentUser(authorization);
		try {
			return MyProfileResponse.of(uploadAvatar.upload(userId, file.getBytes()));
		}
		catch (IOException ex) {
			throw new UploadException(400, "INVALID_REQUEST", "file could not be read");
		}
	}

	@GetMapping("/search")
	SearchResponse search(@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
			@RequestParam(required = false) String q, @RequestParam(required = false) String cursor,
			@RequestParam(defaultValue = "20") int limit) {
		UUID viewerId = currentUser(authorization);
		if (q == null || q.isBlank() || q.trim().length() > MAX_QUERY_LENGTH) {
			throw RequestValidator.badRequest("q must be 1-" + MAX_QUERY_LENGTH + " characters");
		}
		if (limit < 1 || limit > MAX_LIMIT) {
			throw RequestValidator.badRequest("limit must be between 1 and " + MAX_LIMIT);
		}
		SearchUsersUseCase.SearchPage page = searchUsers.search(viewerId, q,
				cursor == null || cursor.isBlank() ? null : cursor, limit);
		return new SearchResponse(page.items().stream().map(PublicProfileResponse::of).toList(), page.nextCursor());
	}

	@GetMapping("/{userId}")
	PublicProfileResponse profile(
			@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
			@PathVariable UUID userId) {
		return PublicProfileResponse.of(getProfile.other(currentUser(authorization), userId));
	}

	private UUID currentUser(String authorization) {
		return tokens.verifyAccessToken(RequestValidator.bearerToken(authorization));
	}
}
