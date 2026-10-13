package com.hwymin.user.application.usecase;

import com.hwymin.user.application.exception.EmailAlreadyVerifiedException;
import com.hwymin.user.application.exception.InvalidOtpException;
import com.hwymin.user.domain.entity.User;
import com.hwymin.user.domain.repository.OtpRepository.Purpose;
import com.hwymin.user.domain.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class VerifyEmailUseCase {

	private final UserRepository users;
	private final ConsumeOtpUseCase otp;

	public VerifyEmailUseCase(UserRepository users, ConsumeOtpUseCase otp) {
		this.users = users;
		this.otp = otp;
	}

	/** Email đã xác minh từ trước → {@link EmailAlreadyVerifiedException}. Lỗi OTP: xem {@link ConsumeOtpUseCase}. */
	@Transactional
	public void verify(String email, String code) {
		Optional<User> found = users.findByEmail(User.normalizeEmail(email));
		if (found.isEmpty()) {
			throw new InvalidOtpException();
		}
		User user = found.get();
		if (user.isEmailVerified()) {
			throw new EmailAlreadyVerifiedException();
		}
		otp.consume(user.getId(), Purpose.EMAIL_VERIFICATION, code);
		user.verifyEmail(); // entity đang được quản lý trong transaction: UPDATE tự chạy lúc commit
	}
}
