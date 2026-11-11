package com.hwymin.user.application.usecase;

import com.hwymin.user.application.exception.UserNotFoundException;
import com.hwymin.user.domain.entity.User;
import com.hwymin.user.domain.port.BlockDirectory;
import com.hwymin.user.domain.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class GetProfileUseCase {

	private final UserRepository users;
	private final BlockDirectory blocks;

	public GetProfileUseCase(UserRepository users, BlockDirectory blocks) {
		this.users = users;
		this.blocks = blocks;
	}

	/** Hồ sơ của chính mình: trả cả khi bị khoá, vì token còn hạn nghĩa là user vừa đăng nhập được. */
	@Transactional(readOnly = true)
	public User own(UUID userId) {
		return users.findById(userId).orElseThrow(UserNotFoundException::new);
	}

	/**
	 * Hồ sơ người khác: chỉ user đã xác minh email và ACTIVE; còn lại coi như không tồn tại (404).
	 * Người đã chặn {@code viewerId} cũng trả 404 y như không tồn tại, để người bị chặn không biết mình bị chặn.
	 * Không có @Transactional: lời gọi friend-service không được giữ kết nối DB trong lúc chờ.
	 */
	public User other(UUID viewerId, UUID userId) {
		if (!viewerId.equals(userId) && blocks.blockersOf(viewerId).contains(userId)) {
			throw new UserNotFoundException();
		}
		return users.findById(userId)
			.filter(u -> u.isEmailVerified() && u.isActive())
			.orElseThrow(UserNotFoundException::new);
	}
}
