package com.hwymin.user.application.usecase;

import com.hwymin.user.application.exception.AccountDisabledException;
import com.hwymin.user.application.exception.EmailNotVerifiedException;
import com.hwymin.user.application.exception.InvalidCredentialsException;
import com.hwymin.user.application.token.AuthTokens;
import com.hwymin.user.application.token.TokenService;
import com.hwymin.user.domain.entity.User;
import com.hwymin.user.domain.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LoginUseCase {

	private final UserRepository users;
	private final PasswordEncoder passwords;
	private final TokenService tokens;

	public LoginUseCase(UserRepository users, PasswordEncoder passwords, TokenService tokens) {
		this.users = users;
		this.passwords = passwords;
		this.tokens = tokens;
	}

	/**
	 * Kiểm mật khẩu TRƯỚC rồi mới báo chưa xác minh / bị khoá: người không biết mật khẩu chỉ nhận một lỗi chung.
	 *
	 * @param deviceId tuỳ chọn, lưu kèm refresh token để sau này liệt kê / đăng xuất theo thiết bị
	 */
	@Transactional
	public AuthTokens login(String email, String password, String deviceId) {
		User user = users.findByEmail(User.normalizeEmail(email))
			.filter(u -> passwords.matches(password, u.getPasswordHash()))
			.orElseThrow(InvalidCredentialsException::new);
		if (!user.isEmailVerified()) {
			throw new EmailNotVerifiedException();
		}
		if (!user.isActive()) {
			throw new AccountDisabledException();
		}
		return tokens.issue(user, deviceId);
	}
}
