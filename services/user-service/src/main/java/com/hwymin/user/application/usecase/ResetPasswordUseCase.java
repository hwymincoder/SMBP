package com.hwymin.user.application.usecase;

import com.hwymin.user.application.exception.InvalidOtpException;
import com.hwymin.user.domain.entity.User;
import com.hwymin.user.domain.repository.OtpRepository.Purpose;
import com.hwymin.user.domain.repository.RefreshTokenRepository;
import com.hwymin.user.domain.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class ResetPasswordUseCase {

	private final UserRepository users;
	private final PasswordEncoder passwords;
	private final ConsumeOtpUseCase otp;
	private final RefreshTokenRepository refreshTokens;

	public ResetPasswordUseCase(UserRepository users, PasswordEncoder passwords, ConsumeOtpUseCase otp,
			RefreshTokenRepository refreshTokens) {
		this.users = users;
		this.passwords = passwords;
		this.otp = otp;
		this.refreshTokens = refreshTokens;
	}

	/**
	 * Đổi mật khẩu bằng OTP rồi thu hồi MỌI phiên đăng nhập: ai đang cầm mật khẩu/refresh token cũ đều bị đăng xuất.
	 * Lỗi OTP: xem {@link ConsumeOtpUseCase}; email không tồn tại cũng trả OTP sai.
	 */
	@Transactional
	public void reset(String email, String code, String newPassword) {
		User user = users.findByEmail(User.normalizeEmail(email)).orElseThrow(InvalidOtpException::new);
		otp.consume(user.getId(), Purpose.PASSWORD_RESET, code);
		user.changePassword(passwords.encode(newPassword));
		refreshTokens.revokeAllActive(user.getId(), Instant.now());
	}
}
