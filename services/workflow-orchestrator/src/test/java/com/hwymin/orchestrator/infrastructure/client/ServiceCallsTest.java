package com.hwymin.orchestrator.infrastructure.client;

import com.hwymin.orchestrator.domain.failure.BusinessFailure;
import com.hwymin.orchestrator.domain.failure.PermanentFailure;
import com.hwymin.orchestrator.domain.failure.TransientFailure;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.client.MockClientHttpResponse;
import org.springframework.web.client.ResourceAccessException;

import java.io.IOException;
import java.net.ConnectException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Cách các trạng thái HTTP được xếp vào ba loại lỗi: đầu vào của cây quyết định trong JobFailureHandler. */
class ServiceCallsTest {

	private static MockClientHttpResponse response(int status, String body) {
		return new MockClientHttpResponse(body.getBytes(), HttpStatus.valueOf(status));
	}

	@ParameterizedTest
	@ValueSource(ints = { 500, 502, 503, 504, 408, 429 })
	void serverErrorsAndRetryAfterStatusesAreTransient(int status) throws IOException {
		assertThat(ServiceCalls.failureFor("svc", response(status, ""), false)).isInstanceOf(TransientFailure.class);
	}

	@ParameterizedTest
	@ValueSource(ints = { 400, 401, 403, 404, 422 })
	void otherClientErrorsAreNeverGoingToHeal(int status) throws IOException {
		assertThat(ServiceCalls.failureFor("svc", response(status, ""), false)).isInstanceOf(PermanentFailure.class);
	}

	@Test
	void conflictIsABusinessRefusalOnlyWhereTheCallExpectsOne() throws IOException {
		MockClientHttpResponse conflict = response(409, "{\"code\":\"USER_BLOCKED\",\"message\":\"blocked\"}");

		assertThat(ServiceCalls.failureFor("svc", conflict, true)).isInstanceOf(BusinessFailure.class)
				.extracting(failure -> ((BusinessFailure) failure).errorCode()).isEqualTo("USER_BLOCKED");
		assertThat(ServiceCalls.failureFor("svc", response(409, "{}"), false)).isInstanceOf(PermanentFailure.class);
	}

	@Test
	void ioErrorsWithoutAStatusAreTransient() {
		assertThatThrownBy(() -> ServiceCalls.call("svc", () -> {
			throw new ResourceAccessException("connection refused", new ConnectException("refused"));
		})).isInstanceOf(TransientFailure.class);
	}
}
