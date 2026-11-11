package com.hwymin.user.application.usecase;

import com.hwymin.user.application.exception.InvalidCredentialsException;
import com.hwymin.user.application.token.AuthTokens;
import com.hwymin.user.application.token.TokenService;
import com.hwymin.user.domain.entity.User;
import com.hwymin.user.domain.entity.UserStatus;
import com.hwymin.user.domain.entity.UserType;
import com.hwymin.user.domain.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Đăng nhập sai mật khẩu, kể cả mật khẩu ngắn hơn 8 ký tự, luôn là INVALID_CREDENTIALS, không phải lỗi định dạng. */
class LoginUseCaseTest {

	private static final String EMAIL = "an@smbp.demo";
	private static final String PASSWORD = "Demo@12345";

	private final UserRepository users = mock(UserRepository.class);
	private final PasswordEncoder passwords = new BCryptPasswordEncoder(4);
	private final TokenService tokens = mock(TokenService.class);
	private final LoginUseCase useCase = new LoginUseCase(users, passwords, tokens);

	private void accountExists() {
		User user = new User(UUID.randomUUID(), EMAIL, passwords.encode(PASSWORD), "An", null, null,
				UserType.EXISTING, UserStatus.ACTIVE, true, Instant.now(), Instant.now());
		when(users.findByEmail(anyString())).thenReturn(Optional.of(user));
		when(tokens.issue(any(), any())).thenReturn(new AuthTokens("at", Duration.ofMinutes(15), "rt"));
	}

	@Test
	void rightPasswordLogsIn() {
		accountExists();
		assertThat(useCase.login(EMAIL, PASSWORD, null).accessToken()).isEqualTo("at");
	}

	@Test
	void wrongPasswordShorterThanTheSignUpMinimumIsInvalidCredentials() {
		accountExists();
		assertThatThrownBy(() -> useCase.login(EMAIL, "123", null)).isInstanceOf(InvalidCredentialsException.class);
	}

	@Test
	void wrongPasswordOfNormalLengthIsInvalidCredentials() {
		accountExists();
		assertThatThrownBy(() -> useCase.login(EMAIL, "Wrong@12345", null))
				.isInstanceOf(InvalidCredentialsException.class);
	}

	@Test
	void passwordLongerThanBcryptCanCheckIsInvalidCredentialsNotACrash() {
		accountExists();
		assertThatThrownBy(() -> useCase.login(EMAIL, "x".repeat(100), null))
				.isInstanceOf(InvalidCredentialsException.class);
	}

	@Test
	void unknownEmailGivesTheSameAnswer() {
		when(users.findByEmail(anyString())).thenReturn(Optional.empty());
		assertThatThrownBy(() -> useCase.login("nobody@smbp.demo", "123", null))
				.isInstanceOf(InvalidCredentialsException.class);
	}
}
