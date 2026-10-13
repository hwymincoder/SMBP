package com.hwymin.user.application.usecase;

import com.hwymin.user.application.exception.UserNotFoundException;
import com.hwymin.user.domain.entity.User;
import com.hwymin.user.domain.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class GetProfileUseCase {

	private final UserRepository users;

	public GetProfileUseCase(UserRepository users) {
		this.users = users;
	}

	/** Hồ sơ của chính mình: trả cả khi bị khoá, vì token còn hạn nghĩa là user vừa đăng nhập được. */
	@Transactional(readOnly = true)
	public User own(UUID userId) {
		return users.findById(userId).orElseThrow(UserNotFoundException::new);
	}

	/** Hồ sơ người khác: chỉ user đã xác minh email và ACTIVE; còn lại coi như không tồn tại (404). */
	@Transactional(readOnly = true)
	public User other(UUID userId) {
		return users.findById(userId)
			.filter(u -> u.isEmailVerified() && u.isActive())
			.orElseThrow(UserNotFoundException::new);
	}
}
