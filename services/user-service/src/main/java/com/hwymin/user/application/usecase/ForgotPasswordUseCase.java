package com.hwymin.user.application.usecase;

import com.hwymin.user.domain.entity.User;
import com.hwymin.user.domain.repository.OtpRepository.Purpose;
import com.hwymin.user.domain.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ForgotPasswordUseCase {

	private final UserRepository users;
	private final IssueOtpUseCase issueOtp;

	public ForgotPasswordUseCase(UserRepository users, IssueOtpUseCase issueOtp) {
		this.users = users;
		this.issueOtp = issueOtp;
	}

	/** Gửi OTP đặt lại mật khẩu nếu email thuộc một tài khoản ACTIVE; mọi trường hợp khác im lặng (controller luôn 202). */
	@Transactional
	public void request(String email) {
		users.findByEmail(User.normalizeEmail(email))
			.filter(User::isActive)
			.ifPresent(user -> issueOtp.issue(user.getId(), user.getEmail(), Purpose.PASSWORD_RESET));
	}
}
