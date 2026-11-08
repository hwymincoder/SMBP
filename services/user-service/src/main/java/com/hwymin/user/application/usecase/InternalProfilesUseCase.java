package com.hwymin.user.application.usecase;

import com.hwymin.user.domain.entity.User;
import com.hwymin.user.domain.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

@Service
public class InternalProfilesUseCase {

	private final UserRepository users;

	public InternalProfilesUseCase(UserRepository users) {
		this.users = users;
	}

	@Transactional(readOnly = true)
	public List<User> profiles(Collection<UUID> userIds) {
		return users.findAllById(userIds);
	}
}
