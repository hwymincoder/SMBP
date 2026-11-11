package com.hwymin.orchestrator.infrastructure.client;

import com.hwymin.orchestrator.domain.failure.BusinessFailure;
import com.hwymin.orchestrator.domain.failure.PermanentFailure;
import com.hwymin.orchestrator.domain.failure.TransientFailure;
import feign.FeignException;
import feign.Request;
import feign.Response;
import feign.RetryableException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ServiceCallsTest {

	private static Request request() {
		return Request.create(Request.HttpMethod.POST, "http://svc/internal/x", Map.of(), null, StandardCharsets.UTF_8,
				null);
	}

	/** The exception Feign's default error decoder throws for a non-2xx answer. */
	private static FeignException answered(int status, String body) {
		Response response = Response.builder().status(status).reason("test").request(request()).headers(Map.of())
				.body(body, StandardCharsets.UTF_8).build();
		return FeignException.errorStatus("Client#method()", response);
	}

	@ParameterizedTest
	@ValueSource(ints = { 500, 502, 503, 504, 408, 429 })
	void serverErrorsAndRetryAfterStatusesAreTransient(int status) {
		assertThat(ServiceCalls.failureFor("svc", answered(status, ""), false)).isInstanceOf(TransientFailure.class);
	}

	@ParameterizedTest
	@ValueSource(ints = { 400, 401, 403, 404, 422 })
	void otherClientErrorsAreNeverGoingToHeal(int status) {
		assertThat(ServiceCalls.failureFor("svc", answered(status, ""), false)).isInstanceOf(PermanentFailure.class);
	}

	@Test
	void conflictIsABusinessRefusalOnlyWhereTheCallExpectsOne() {
		FeignException conflict = answered(409, "{\"code\":\"USER_BLOCKED\",\"message\":\"blocked\"}");
		assertThatThrownBy(() -> ServiceCalls.call("svc", () -> {
			throw conflict;
		}, true)).isInstanceOf(BusinessFailure.class)
				.extracting(failure -> ((BusinessFailure) failure).errorCode()).isEqualTo("USER_BLOCKED");
		assertThat(ServiceCalls.failureFor("svc", answered(409, "{}"), false)).isInstanceOf(PermanentFailure.class);
	}

	@Test
	void conflictWithoutACodeStillCarriesAGenericBusinessCode() {
		assertThat(ServiceCalls.failureFor("svc", answered(409, "not json"), true)).isInstanceOf(BusinessFailure.class)
				.extracting(failure -> ((BusinessFailure) failure).errorCode()).isEqualTo("BUSINESS_RULE_REFUSED");
	}

	@Test
	void ioErrorsWithoutAStatusAreTransient() {
		// Connection refused / read timeout: Feign throws RetryableException with status -1.
		assertThatThrownBy(() -> ServiceCalls.call("svc", () -> {
			throw new RetryableException(-1, "connection refused", Request.HttpMethod.POST, (Long) null, request());
		})).isInstanceOf(TransientFailure.class);
	}
}
