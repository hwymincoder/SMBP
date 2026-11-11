package com.hwymin.user.application.usecase;

import com.hwymin.user.application.exception.DependencyUnavailableException;
import com.hwymin.user.application.exception.UserNotFoundException;
import com.hwymin.user.domain.entity.User;
import com.hwymin.user.domain.entity.UserStatus;
import com.hwymin.user.domain.entity.UserType;
import com.hwymin.user.domain.port.BlockDirectory;
import com.hwymin.user.domain.repository.UserRepository;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class GetProfileUseCaseTest {

	private final UserRepository users = mock(UserRepository.class);
	private final BlockDirectory blocks = mock(BlockDirectory.class);
	private final GetProfileUseCase useCase = new GetProfileUseCase(users, blocks);

	private final UUID viewer = UUID.randomUUID();
	private final User target = new User(UUID.randomUUID(), "t@b.c", "h", "Target", null, null, UserType.EXISTING,
			UserStatus.ACTIVE, true, Instant.now(), Instant.now());

	@Test
	void profileOfSomeoneWhoDidNotBlockTheViewerIsReturned() {
		when(blocks.blockersOf(viewer)).thenReturn(Set.of());
		when(users.findById(target.getId())).thenReturn(Optional.of(target));

		assertThat(useCase.other(viewer, target.getId())).isSameAs(target);
	}

	@Test
	void blockerLooksMissingToThePersonTheyBlocked() {
		when(blocks.blockersOf(viewer)).thenReturn(Set.of(target.getId()));

		assertThatThrownBy(() -> useCase.other(viewer, target.getId())).isInstanceOf(UserNotFoundException.class);
		verify(users, never()).findById(any());
	}

	@Test
	void ownProfileThroughThePublicEndpointNeverAsksFriendService() {
		when(users.findById(viewer)).thenReturn(Optional.of(new User(viewer, "v@b.c", "h", "Me", null, null,
				UserType.NEW, UserStatus.ACTIVE, true, Instant.now(), Instant.now())));

		assertThat(useCase.other(viewer, viewer).getId()).isEqualTo(viewer);
		verify(blocks, never()).blockersOf(any());
	}

	@Test
	void friendServiceDownFailsClosed() {
		when(blocks.blockersOf(viewer)).thenThrow(new DependencyUnavailableException("friend-service"));

		assertThatThrownBy(() -> useCase.other(viewer, target.getId()))
				.isInstanceOf(DependencyUnavailableException.class);
	}
}
