package com.hwymin.orchestrator.infrastructure.client;

import com.hwymin.orchestrator.domain.failure.BusinessFailure;
import com.hwymin.orchestrator.domain.failure.PermanentFailure;
import com.hwymin.orchestrator.domain.failure.TransientFailure;
import feign.FeignException;
import tools.jackson.databind.json.JsonMapper;

import java.util.function.Supplier;

/**
 * Turns a failed OpenFeign call into the failure types the job workers understand, so Zeebe knows whether to retry:
 * <ul>
 * <li>no HTTP status (connection refused, timeout: Feign reports status -1) or 5xx/408/429 → {@link TransientFailure}</li>
 * <li>409 on a call that expects a business refusal → {@link BusinessFailure} carrying the {@code code} of the body</li>
 * <li>any other status (other 4xx, unreadable 2xx body) → {@link PermanentFailure}</li>
 * </ul>
 */
final class ServiceCalls {

	private static final JsonMapper JSON = JsonMapper.builder().build();

	private ServiceCalls() {
	}

	static <T> T call(String service, Supplier<T> request) {
		return call(service, request, false);
	}

	/** @param businessRefusal true when a 409 from this call is a business answer (e.g. USER_BLOCKED), not a bug */
	static <T> T call(String service, Supplier<T> request, boolean businessRefusal) {
		try {
			return request.get();
		}
		catch (FeignException ex) {
			throw failureFor(service, ex, businessRefusal);
		}
	}

	static RuntimeException failureFor(String service, FeignException ex, boolean businessRefusal) {
		if (ex.status() <= 0) {
			return new TransientFailure(service + " unreachable: " + ex.getMessage(), ex);
		}
		return failureFor(service, ex.status(), ex.contentUTF8(), businessRefusal);
	}

	static RuntimeException failureFor(String service, int status, String body, boolean businessRefusal) {
		String what = service + " answered " + status;
		if (businessRefusal && status == 409) {
			return new BusinessFailure(businessCode(body), what);
		}
		if (status >= 500 || status == 408 || status == 429) {
			return new TransientFailure(what);
		}
		return new PermanentFailure(what);
	}

	private static String businessCode(String body) {
		try {
			String code = body == null || body.isBlank() ? null : JSON.readTree(body).path("code").asString();
			return code == null || code.isBlank() ? "BUSINESS_RULE_REFUSED" : code;
		}
		catch (RuntimeException ex) {
			return "BUSINESS_RULE_REFUSED";
		}
	}
}
