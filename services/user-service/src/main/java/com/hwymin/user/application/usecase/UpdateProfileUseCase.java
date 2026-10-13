package com.hwymin.user.application.usecase;

import com.hwymin.user.application.exception.UserNotFoundException;
import com.hwymin.user.domain.entity.User;
import com.hwymin.user.domain.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class UpdateProfileUseCase {

	private final UserRepository users;

	public UpdateProfileUseCase(UserRepository users) {
		this.users = users;
	}

	/** null = giữ nguyên; chuỗi rỗng ở bio/avatarUrl = xoá. Đầu vào đã được api kiểm độ dài và định dạng. */
	@Transactional
	public User update(UUID userId, String displayName, String bio, String avatarUrl) {
		User user = users.findById(userId).orElseThrow(UserNotFoundException::new);
		user.updateProfile(displayName, bio, avatarUrl);
		return user;
	}
}
