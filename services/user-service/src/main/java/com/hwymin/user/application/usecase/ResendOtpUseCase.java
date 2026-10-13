package com.hwymin.user.application.usecase;

import com.hwymin.user.domain.entity.User;
import com.hwymin.user.domain.repository.OtpRepository;
import com.hwymin.user.domain.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class ResendOtpUseCase {

	private final UserRepository users;
	private final IssueOtpUseCase issueOtp;

	public ResendOtpUseCase(UserRepository users, IssueOtpUseCase issueOtp) {
		this.users = users;
		this.issueOtp = issueOtp;
	}

	/**
	 * Không trả gì trong mọi trường hợp (email không tồn tại, đã xác minh, đang cooldown): controller luôn trả 202.
	 */
	@Transactional
	public void resend(String email) {
		Optional<User> found = users.findByEmail(User.normalizeEmail(email));
		if (found.isEmpty() || found.get().isEmailVerified()) {
			return;
		}
		issueOtp.issue(found.get().getId(), found.get().getEmail(), OtpRepository.Purpose.EMAIL_VERIFICATION);
	}
}
