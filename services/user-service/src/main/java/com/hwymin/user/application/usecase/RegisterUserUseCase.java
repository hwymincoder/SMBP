package com.hwymin.user.application.usecase;

import com.hwymin.user.application.exception.EmailAlreadyUsedException;
import com.hwymin.user.domain.entity.User;
import com.hwymin.user.domain.repository.OtpRepository;
import com.hwymin.user.domain.repository.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class RegisterUserUseCase {

	private final UserRepository users;
	private final PasswordEncoder passwords;
	private final IssueOtpUseCase issueOtp;

	public RegisterUserUseCase(UserRepository users, PasswordEncoder passwords, IssueOtpUseCase issueOtp) {
		this.users = users;
		this.passwords = passwords;
		this.issueOtp = issueOtp;
	}

	/** Một transaction: INSERT users + outbox event gửi OTP. User được tạo thì chắc chắn email OTP được gửi, và ngược lại. */
	@Transactional
	public UUID register(String email, String password, String displayName) {
		String normalized = User.normalizeEmail(email);
		User user;
		try {
			// saveAndFlush: INSERT chạy ngay để vi phạm UNIQUE(email) nổ ra ở đây, không phải lúc commit.
			user = users.saveAndFlush(new User(normalized, passwords.encode(password), displayName));
		}
		catch (DataIntegrityViolationException ex) {
			// UNIQUE(email) là chốt chặn thật: hai request đăng ký cùng email cùng lúc thì chỉ một cái qua.
			throw new EmailAlreadyUsedException(normalized);
		}
		issueOtp.issue(user.getId(), normalized, OtpRepository.Purpose.EMAIL_VERIFICATION);
		return user.getId();
	}
}
