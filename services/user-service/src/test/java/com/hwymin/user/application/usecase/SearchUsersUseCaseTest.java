package com.hwymin.user.application.usecase;

import com.hwymin.user.domain.port.BlockDirectory;
import com.hwymin.user.domain.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SearchUsersUseCaseTest {

	private final UserRepository users = mock(UserRepository.class);
	private final BlockDirectory blocks = mock(BlockDirectory.class);
	private final SearchUsersUseCase useCase = new SearchUsersUseCase(users, blocks);

	private final UUID viewer = UUID.randomUUID();

	@SuppressWarnings("unchecked")
	private Collection<UUID> excludedOnFirstPage() {
		ArgumentCaptor<Collection<UUID>> excluded = ArgumentCaptor.forClass(Collection.class);
		verify(users).searchByDisplayName(eq("%an%"), excluded.capture(), any());
		return excluded.getValue();
	}

	@Test
	void usersWhoBlockedTheSearcherAreExcludedInTheQuery() {
		UUID blocker = UUID.randomUUID();
		when(blocks.blockersOf(viewer)).thenReturn(Set.of(blocker));
		when(users.searchByDisplayName(anyString(), any(), any())).thenReturn(List.of());

		useCase.search(viewer, "An", null, 20);

		assertThat(excludedOnFirstPage()).containsExactly(blocker);
	}

	@Test
	void nobodyBlockedTheSearcherStillPassesANonEmptyExclusionList() {
		when(blocks.blockersOf(viewer)).thenReturn(Set.of());
		when(users.searchByDisplayName(anyString(), any(), any())).thenReturn(List.of());

		useCase.search(viewer, "An", null, 20);

		// "not in ()" is not valid SQL, so an empty set becomes a placeholder id no user can have.
		assertThat(excludedOnFirstPage()).containsExactly(new UUID(0L, 0L));
	}

	@Test
	void nextPagesAreFilteredToo() {
		UUID blocker = UUID.randomUUID();
		when(blocks.blockersOf(viewer)).thenReturn(Set.of(blocker));
		String cursor = java.util.Base64.getUrlEncoder().withoutPadding()
				.encodeToString(("An|" + UUID.randomUUID()).getBytes(java.nio.charset.StandardCharsets.UTF_8));

		useCase.search(viewer, "An", cursor, 20);

		verify(users).searchByDisplayNameAfter(eq("%an%"), eq(Set.of(blocker)), eq("An"), any(), any());
	}
}
