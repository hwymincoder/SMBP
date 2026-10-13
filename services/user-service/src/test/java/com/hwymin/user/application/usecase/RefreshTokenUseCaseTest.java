package com.hwymin.user.application.usecase;

import com.hwymin.user.application.exception.AccountDisabledException;
import com.hwymin.user.application.exception.InvalidRefreshTokenException;
import com.hwymin.user.application.token.AuthTokens;
import com.hwymin.user.application.token.TokenService;
import com.hwymin.user.domain.entity.RefreshToken;
import com.hwymin.user.domain.entity.User;
import com.hwymin.user.domain.entity.UserStatus;
import com.hwymin.user.domain.entity.UserType;
import com.hwymin.user.domain.repository.RefreshTokenRepository;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Refresh rotation: token dùng một lần; token đã thu hồi bị dùng lại thì thu hồi mọi phiên của user. */
class RefreshTokenUseCaseTest {

	private final RefreshTokenRepository repo = mock(RefreshTokenRepository.class);
	private final TokenService tokens = mock(TokenService.class);
	private final RefreshTokenUseCase useCase = new RefreshTokenUseCase(repo, tokens);

	private static User user(UserStatus status) {
		return new User(UUID.randomUUID(), "a@b.c", "hash", null, null, null, UserType.NEW, status, true,
				Instant.now(), Instant.now());
	}

	private RefreshToken stored(User user, Instant expiresAt, Instant revokedAt) {
		RefreshToken token = new RefreshToken(UUID.randomUUID(), user, TokenService.hash("rt"), "phone", expiresAt,
				revokedAt, Instant.now());
		when(repo.findByTokenHash(TokenService.hash("rt"))).thenReturn(Optional.of(token));
		return token;
	}

	@Test
	void validTokenIsRevokedAndExchangedForANewPair() {
		User user = user(UserStatus.ACTIVE);
		RefreshToken current = stored(user, Instant.now().plus(Duration.ofDays(1)), null);
		AuthTokens next = new AuthTokens("at", Duration.ofMinutes(15), "rt2");
		when(tokens.issue(user, "phone")).thenReturn(next);

		assertThat(useCase.refresh("rt")).isSameAs(next);
		assertThat(current.isRevoked()).isTrue();
	}

	@Test
	void reusedRevokedTokenRevokesEverySessionOfTheUser() {
		User user = user(UserStatus.ACTIVE);
		stored(user, Instant.now().plus(Duration.ofDays(1)), Instant.now().minusSeconds(5));

		assertThatThrownBy(() -> useCase.refresh("rt")).isInstanceOf(InvalidRefreshTokenException.class);
		verify(repo).revokeAllActive(eq(user.getId()), any());
		verify(tokens, never()).issue(any(), any());
	}

	@Test
	void unknownOrExpiredTokenIsRejected() {
		assertThatThrownBy(() -> useCase.refresh("unknown")).isInstanceOf(InvalidRefreshTokenException.class);

		stored(user(UserStatus.ACTIVE), Instant.now().minusSeconds(1), null);
		assertThatThrownBy(() -> useCase.refresh("rt")).isInstanceOf(InvalidRefreshTokenException.class);
		verify(tokens, never()).issue(any(), any());
	}

	@Test
	void lockedUserCannotRefreshAndLosesTheToken() {
		RefreshToken current = stored(user(UserStatus.LOCKED), Instant.now().plus(Duration.ofDays(1)), null);

		assertThatThrownBy(() -> useCase.refresh("rt")).isInstanceOf(AccountDisabledException.class);
		assertThat(current.isRevoked()).isTrue();
	}
}
