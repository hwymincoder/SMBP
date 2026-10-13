package com.hwymin.user.application.usecase;

import com.hwymin.user.application.command.FriendshipCreatedCommand;
import com.hwymin.user.domain.entity.User;
import com.hwymin.user.domain.entity.UserStatus;
import com.hwymin.user.domain.entity.UserType;
import com.hwymin.user.domain.repository.UserRepository;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class MarkExistingUsersUseCaseTest {

	private final UserRepository users = mock(UserRepository.class);
	private final MarkExistingUsersUseCase useCase = new MarkExistingUsersUseCase(users);

	private static User newUser() {
		return new User(UUID.randomUUID(), "a@b.c", "h", null, null, null, UserType.NEW, UserStatus.ACTIVE, true,
				Instant.now(), Instant.now());
	}

	@Test
	void bothFriendsBecomeExistingAndRedeliveryChangesNothing() {
		User a = newUser();
		User b = newUser();
		FriendshipCreatedCommand command = new FriendshipCreatedCommand(a.getId(), b.getId());
		when(users.findAllById(List.of(a.getId(), b.getId()))).thenReturn(List.of(a, b));

		useCase.onFriendshipCreated(command);
		useCase.onFriendshipCreated(command); // Kafka giao lại cùng event

		assertThat(a.getUserType()).isEqualTo(UserType.EXISTING);
		assertThat(b.getUserType()).isEqualTo(UserType.EXISTING);
	}
}
