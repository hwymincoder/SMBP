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

/** Dịch kết quả gọi HTTP thành đúng một trong ba loại lỗi mà JobFailureHandler phân biệt. */
final class ServiceCalls {

	private static final JsonMapper JSON = JsonMapper.builder().build();

	private ServiceCalls() {
	}

	/** Lỗi I/O (timeout, connection refused, reset) không có mã trạng thái: coi là tạm thời. */
	static <T> T call(String service, Supplier<T> request) {
		try {
			return request.get();
		}
		catch (ResourceAccessException ex) {
			throw new TransientFailure(service + " unreachable: " + ex.getMessage(), ex);
		}
	}

	/**
	 * @param businessRefusal true nếu 409 của lệnh gọi này nghĩa là quy tắc nghiệp vụ từ chối (chỉ bước confirm);
	 *                        ở các bước khác 409 là bất thường nên bị coi là lỗi vĩnh viễn
	 */
	static RuntimeException failureFor(String service, ClientHttpResponse response, boolean businessRefusal)
			throws IOException {
		HttpStatusCode status = response.getStatusCode();
		String what = service + " answered " + status.value();
		if (businessRefusal && status.value() == HttpStatus.CONFLICT.value()) {
			return new BusinessFailure(businessCode(response), what);
		}
		// 5xx: máy chủ đang lỗi/quá tải; 408, 429: máy chủ bảo thử lại sau. Đều có thể tự khỏi.
		if (status.is5xxServerError() || status.value() == 408 || status.value() == 429) {
			return new TransientFailure(what);
		}
		// Còn lại (400, 404, 409 ngoài dự kiến...): lỗi của người gọi hoặc bug, thử lại thì vẫn lỗi.
		return new PermanentFailure(what);
	}

	private static String businessCode(ClientHttpResponse response) throws IOException {
		String code = JSON.readTree(response.getBody()).path("code").asString();
		return code == null || code.isBlank() ? "BUSINESS_RULE_REFUSED" : code;
	}
}
