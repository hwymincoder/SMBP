package com.hwymin.user.application.usecase;

import com.hwymin.user.application.exception.InvalidOtpException;
import com.hwymin.user.application.exception.OtpExpiredException;
import com.hwymin.user.application.exception.TooManyAttemptsException;
import com.hwymin.user.domain.repository.OtpRepository;
import com.hwymin.user.domain.repository.OtpRepository.Purpose;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ConsumeOtpUseCaseTest {

	private final OtpRepository otps = mock(OtpRepository.class);
	private final ConsumeOtpUseCase useCase = new ConsumeOtpUseCase(otps);
	private final UUID userId = UUID.randomUUID();

	private void attempt(boolean matches, long attempts) {
		when(otps.recordAttempt(userId, Purpose.PASSWORD_RESET, "123456"))
			.thenReturn(Optional.of(new OtpRepository.Attempt(matches, attempts)));
	}

	@Test
	void correctCodeIsDeletedSoItCannotBeReused() {
		attempt(true, 1);
		useCase.consume(userId, Purpose.PASSWORD_RESET, "123456");
		verify(otps).delete(userId, Purpose.PASSWORD_RESET);
	}

	@Test
	void wrongCodeTooManyAttemptsAndNoCodeAreRejectedWithoutDeleting() {
		attempt(false, 1);
		assertThatThrownBy(() -> useCase.consume(userId, Purpose.PASSWORD_RESET, "123456"))
			.isInstanceOf(InvalidOtpException.class);

		attempt(true, ConsumeOtpUseCase.MAX_ATTEMPTS + 1);
		assertThatThrownBy(() -> useCase.consume(userId, Purpose.PASSWORD_RESET, "123456"))
			.isInstanceOf(TooManyAttemptsException.class);

		when(otps.recordAttempt(userId, Purpose.PASSWORD_RESET, "123456")).thenReturn(Optional.empty());
		assertThatThrownBy(() -> useCase.consume(userId, Purpose.PASSWORD_RESET, "123456"))
			.isInstanceOf(OtpExpiredException.class);

		verify(otps, never()).delete(any(), any());
	}
}
