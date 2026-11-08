package com.hwymin.orchestrator.infrastructure.client;

import com.hwymin.orchestrator.domain.failure.BusinessFailure;
import com.hwymin.orchestrator.domain.failure.PermanentFailure;
import com.hwymin.orchestrator.domain.failure.TransientFailure;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.web.client.ResourceAccessException;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.util.function.Supplier;

final class ServiceCalls {

	private static final JsonMapper JSON = JsonMapper.builder().build();

	private ServiceCalls() {
	}

	static <T> T call(String service, Supplier<T> request) {
		try {
			return request.get();
		}
		catch (ResourceAccessException ex) {
			throw new TransientFailure(service + " unreachable: " + ex.getMessage(), ex);
		}
	}

	static RuntimeException failureFor(String service, ClientHttpResponse response, boolean businessRefusal)
			throws IOException {
		HttpStatusCode status = response.getStatusCode();
		String what = service + " answered " + status.value();
		if (businessRefusal && status.value() == HttpStatus.CONFLICT.value()) {
			return new BusinessFailure(businessCode(response), what);
		}
		if (status.is5xxServerError() || status.value() == 408 || status.value() == 429) {
			return new TransientFailure(what);
		}
		return new PermanentFailure(what);
	}

	private static String businessCode(ClientHttpResponse response) throws IOException {
		String code = JSON.readTree(response.getBody()).path("code").asString();
		return code == null || code.isBlank() ? "BUSINESS_RULE_REFUSED" : code;
	}
}
