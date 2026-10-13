package com.hwymin.user.api.controller;

import com.hwymin.user.api.dto.RegisterRequest;
import com.hwymin.user.api.dto.RegisterResponse;
import com.hwymin.user.api.dto.ResendOtpRequest;
import com.hwymin.user.api.dto.VerifyEmailRequest;
import com.hwymin.user.application.usecase.RegisterUserUseCase;
import com.hwymin.user.application.usecase.ResendOtpUseCase;
import com.hwymin.user.application.usecase.VerifyEmailUseCase;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Đăng ký tài khoản và xác minh email. */
// Path "/users": khớp quy ước gateway = số nhiều của TÊN SERVICE (xem FriendController), route /users/** có sẵn.
@RestController
@RequestMapping("/users")
class UserController {

	private final RegisterUserUseCase register;
	private final VerifyEmailUseCase verifyEmail;
	private final ResendOtpUseCase resendOtp;

	UserController(RegisterUserUseCase register, VerifyEmailUseCase verifyEmail, ResendOtpUseCase resendOtp) {
		this.register = register;
		this.verifyEmail = verifyEmail;
		this.resendOtp = resendOtp;
	}

	@PostMapping("/register")
	@ResponseStatus(HttpStatus.CREATED)
	RegisterResponse register(@RequestBody RegisterRequest request) {
		RequestValidator.requireEmail(request.email());
		RequestValidator.requirePassword(request.password());
		if (request.displayName() != null && request.displayName().length() > RequestValidator.MAX_NAME_LENGTH) {
			throw RequestValidator.badRequest("displayName must be at most " + RequestValidator.MAX_NAME_LENGTH + " characters");
		}
		return new RegisterResponse(register.register(request.email(), request.password(), request.displayName()));
	}

	@PostMapping("/verify-email")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void verifyEmail(@RequestBody VerifyEmailRequest request) {
		RequestValidator.requireEmail(request.email());
		RequestValidator.requireOtp(request.otp());
		verifyEmail.verify(request.email(), request.otp());
	}

	/** Luôn 202, kể cả khi email không tồn tại hoặc đang cooldown. */
	@PostMapping("/resend-otp")
	@ResponseStatus(HttpStatus.ACCEPTED)
	void resendOtp(@RequestBody ResendOtpRequest request) {
		RequestValidator.requireEmail(request.email());
		resendOtp.resend(request.email());
	}
}
