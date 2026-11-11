package com.hwymin.user.api.controller;

import com.hwymin.user.api.dto.ForgotPasswordRequest;
import com.hwymin.user.api.dto.LoginRequest;
import com.hwymin.user.api.dto.RefreshTokenRequest;
import com.hwymin.user.api.dto.ResetPasswordRequest;
import com.hwymin.user.api.dto.TokenResponse;
import com.hwymin.user.application.token.AuthTokens;
import com.hwymin.user.application.usecase.ForgotPasswordUseCase;
import com.hwymin.user.application.usecase.LoginUseCase;
import com.hwymin.user.application.usecase.LogoutUseCase;
import com.hwymin.user.application.usecase.RefreshTokenUseCase;
import com.hwymin.user.application.usecase.ResetPasswordUseCase;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Phiên đăng nhập: đăng nhập, làm mới token, đăng xuất, quên / đặt lại mật khẩu. */
@RestController
@RequestMapping("/api/v1/auth")
class AuthController {

	private static final int MAX_DEVICE_ID_LENGTH = 255;

	private final LoginUseCase login;
	private final RefreshTokenUseCase refresh;
	private final LogoutUseCase logout;
	private final ForgotPasswordUseCase forgotPassword;
	private final ResetPasswordUseCase resetPassword;

	AuthController(LoginUseCase login, RefreshTokenUseCase refresh, LogoutUseCase logout,
			ForgotPasswordUseCase forgotPassword, ResetPasswordUseCase resetPassword) {
		this.login = login;
		this.refresh = refresh;
		this.logout = logout;
		this.forgotPassword = forgotPassword;
		this.resetPassword = resetPassword;
	}

	@PostMapping("/login")
	TokenResponse login(@RequestBody LoginRequest request) {
		RequestValidator.requireEmail(request.email());
		// Không áp luật đặt mật khẩu (tối thiểu 8 ký tự) khi đăng nhập: gõ sai mật khẩu ngắn vẫn là "sai mật khẩu"
		// (401 INVALID_CREDENTIALS), không phải 400. Luật đó chỉ dùng cho đăng ký và đặt lại mật khẩu.
		// Chỉ chặn rỗng (không dùng isBlank): đăng ký cho phép mật khẩu toàn dấu cách, người đó vẫn phải đăng nhập được.
		if (request.password() == null || request.password().isEmpty()) {
			throw RequestValidator.badRequest("password is required");
		}
		if (request.deviceId() != null && request.deviceId().length() > MAX_DEVICE_ID_LENGTH) {
			throw RequestValidator.badRequest("deviceId must be at most " + MAX_DEVICE_ID_LENGTH + " characters");
		}
		return response(login.login(request.email(), request.password(), request.deviceId()));
	}

	@PostMapping("/refresh")
	TokenResponse refresh(@RequestBody RefreshTokenRequest request) {
		RequestValidator.requireNotBlank(request.refreshToken(), "refreshToken");
		return response(refresh.refresh(request.refreshToken()));
	}

	/** Luôn 204, kể cả token không tồn tại hoặc đã thu hồi (đăng xuất hai lần không phải lỗi). */
	@PostMapping("/logout")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void logout(@RequestBody RefreshTokenRequest request) {
		RequestValidator.requireNotBlank(request.refreshToken(), "refreshToken");
		logout.logout(request.refreshToken());
	}

	/** Luôn 202, kể cả khi email không tồn tại hoặc đang cooldown. */
	@PostMapping("/forgot-password")
	@ResponseStatus(HttpStatus.ACCEPTED)
	void forgotPassword(@RequestBody ForgotPasswordRequest request) {
		RequestValidator.requireEmail(request.email());
		forgotPassword.request(request.email());
	}

	@PostMapping("/reset-password")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void resetPassword(@RequestBody ResetPasswordRequest request) {
		RequestValidator.requireEmail(request.email());
		RequestValidator.requireOtp(request.otp());
		RequestValidator.requirePassword(request.newPassword());
		resetPassword.reset(request.email(), request.otp(), request.newPassword());
	}

	private static TokenResponse response(AuthTokens tokens) {
		return new TokenResponse(tokens.accessToken(), "Bearer", tokens.accessTokenTtl().toSeconds(),
				tokens.refreshToken());
	}
}
