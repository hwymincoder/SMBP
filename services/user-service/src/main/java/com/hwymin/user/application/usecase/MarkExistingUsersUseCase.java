package com.hwymin.user.application.usecase;

import com.hwymin.user.application.command.FriendshipCreatedCommand;
import com.hwymin.user.domain.entity.User;
import com.hwymin.user.domain.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * user_type (SNM-112): NEW = chưa có bạn bè, feed hiện system feed để không trống; EXISTING = đã có ít nhất một người
 * bạn, feed hiện bài của bạn bè. Kết bạn là việc của friend-service, nên ở đây chỉ nghe event của nó.
 * Không dùng inbox: Kafka giao lại event thì chỉ gán EXISTING thêm lần nữa, kết quả không đổi.
 */
@Service
public class MarkExistingUsersUseCase {

	private final UserRepository users;

	public MarkExistingUsersUseCase(UserRepository users) {
		this.users = users;
	}

	/** Cả hai người trong tình bạn mới đều thành EXISTING; user không tồn tại thì bỏ qua. */
	@Transactional
	public void onFriendshipCreated(FriendshipCreatedCommand command) {
		users.findAllById(List.of(command.userId(), command.friendId())).forEach(User::markExisting);
	}
}
