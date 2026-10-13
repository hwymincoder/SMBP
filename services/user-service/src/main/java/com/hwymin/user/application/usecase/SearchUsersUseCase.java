package com.hwymin.user.application.usecase;

import com.hwymin.user.domain.entity.User;
import com.hwymin.user.domain.repository.UserRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
public class SearchUsersUseCase {

	private final UserRepository users;

	public SearchUsersUseCase(UserRepository users) {
		this.users = users;
	}

	/** Chứa {@code query} (không phân biệt hoa/thường). '%' và '_' người dùng gõ được tìm đúng nghĩa đen. */
	@Transactional(readOnly = true)
	public List<User> search(String query, int limit) {
		String escaped = query.trim().toLowerCase(Locale.ROOT).replace("!", "!!").replace("%", "!%").replace("_", "!_");
		return users.searchByDisplayName("%" + escaped + "%", PageRequest.of(0, limit));
	}
}
