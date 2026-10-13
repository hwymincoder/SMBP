package com.hwymin.user.application.token;

import com.hwymin.user.application.exception.InvalidAccessTokenException;
import com.hwymin.user.domain.entity.User;
import com.hwymin.user.domain.entity.UserStatus;
import com.hwymin.user.domain.entity.UserType;
import com.hwymin.user.domain.repository.RefreshTokenRepository;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

class TokenServiceTest {

	private final RefreshTokenRepository refreshTokens = mock(RefreshTokenRepository.class);
	private final User user = new User(UUID.randomUUID(), "a@b.c", "hash", "A", null, null, UserType.NEW,
			UserStatus.ACTIVE, true, Instant.now(), Instant.now());

	private static RSAKey key() throws Exception {
		return new RSAKeyGenerator(2048).keyID("k1").generate();
	}

	@Test
	void issuedAccessTokenVerifiesToItsUser() throws Exception {
		TokenService tokens = new TokenService(key(), refreshTokens);
		AuthTokens issued = tokens.issue(user, "phone");

		assertThat(tokens.verifyAccessToken(issued.accessToken())).isEqualTo(user.getId());
		assertThat(issued.refreshToken()).isNotBlank();
		assertThat(TokenService.hash(issued.refreshToken())).hasSize(64).isNotEqualTo(issued.refreshToken());
	}

	@Test
	void tokenSignedByAnotherKeyIsRejected() throws Exception {
		String foreign = new TokenService(key(), refreshTokens).issue(user, null).accessToken();

		assertThatThrownBy(() -> new TokenService(key(), refreshTokens).verifyAccessToken(foreign))
			.isInstanceOf(InvalidAccessTokenException.class);
	}

	@Test
	void tamperedMissingOrGarbageTokenIsRejected() throws Exception {
		TokenService tokens = new TokenService(key(), refreshTokens);
		String token = tokens.issue(user, null).accessToken();
		String[] parts = token.split("\\.");
		String tampered = parts[0] + "." + parts[1] + "x." + parts[2];

		for (String bad : new String[] { tampered, "not-a-jwt", "", null }) {
			assertThatThrownBy(() -> tokens.verifyAccessToken(bad)).isInstanceOf(InvalidAccessTokenException.class);
		}
	}
}
