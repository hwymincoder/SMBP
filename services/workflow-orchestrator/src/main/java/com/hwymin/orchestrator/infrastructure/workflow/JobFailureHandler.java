package com.hwymin.orchestrator.infrastructure.workflow;

import com.hwymin.orchestrator.config.BackfillProperties;
import com.hwymin.orchestrator.domain.failure.BusinessFailure;
import com.hwymin.orchestrator.domain.failure.TransientFailure;
import io.camunda.client.api.response.ActivatedJob;
import io.camunda.client.api.worker.JobClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Cây quyết định khi một worker gặp lỗi. Đây là nơi DUY NHẤT quyết định gọi failJob hay throwError, và là toàn bộ "logic
 * saga" phía service: không có bảng trạng thái, không có job phục hồi, không có vòng retry riêng. Zeebe đã giữ mọi
 * trạng thái (đang ở bước nào, còn mấy lần retry, có incident không) và tự phục hồi khi service khởi động lại.
 * <p>
 * Retry chỉ có MỘT tầng: retry của job trong Zeebe (số lần cấu hình ở {@code retries} của service task trong BPMN).
 * Client HTTP đã tắt retry của nó. Nếu client cũng retry thì mỗi lần Zeebe thử lại sẽ nhân lên thành N lần gọi thật.
 */
@Component
public class JobFailureHandler {

	private static final Logger log = LoggerFactory.getLogger(JobFailureHandler.class);

	private final BackfillProperties properties;

	public JobFailureHandler(BackfillProperties properties) {
		this.properties = properties;
	}

	public void handle(JobClient client, ActivatedJob job, Exception failure) {
		if (failure instanceof BusinessFailure business) {
			// NHÁNH 3 - lỗi NGHIỆP VỤ (ví dụ user bị khoá): throwError. Đây không phải sự cố nên không failJob (retry
			// vô ích, hết retry còn thành incident). throwError biến nó thành lỗi BPMN: error boundary event bắt lấy và
			// đi tới compensation, hoàn tác phần các bước trước đã làm.
			log.info("Job {} ({}): business error {}: {}", job.getKey(), job.getElementId(), business.errorCode(),
					business.getMessage());
			client.newThrowErrorCommand(job).errorCode(business.errorCode()).errorMessage(business.getMessage()).send()
					.join();
		}
		else if (failure instanceof TransientFailure) {
			// NHÁNH 1 - lỗi hạ tầng TẠM THỜI (timeout, 503, connection refused): failJob với retries giảm một, để ZEEBE
			// giao lại job sau retryBackoff. Hết retries thì Zeebe tự tạo incident cho người vận hành xử lý.
			int remaining = Math.max(0, job.getRetries() - 1);
			log.warn("Job {} ({}): transient failure, {} retries left: {}", job.getKey(), job.getElementId(), remaining,
					failure.getMessage());
			client.newFailCommand(job).retries(remaining).retryBackoff(properties.retryBackoff())
					.errorMessage(failure.getMessage()).send().join();
		}
		else {
			// NHÁNH 2 - lỗi KHÔNG BAO GIỜ TỰ KHỎI (400, bug, mọi ngoại lệ không lường trước): failJob với retries = 0. Zeebe
			// tạo incident NGAY, không lãng phí các lần retry, và KHÔNG compensation: đây không phải lỗi nghiệp vụ, nên
			// hoàn tác tự động chỉ che giấu một bug. Người vận hành sửa nguyên nhân rồi resolve incident trong Operate.
			log.error("Job {} ({}): permanent failure, raising incident: {}", job.getKey(), job.getElementId(),
					failure.toString());
			client.newFailCommand(job).retries(0).errorMessage(String.valueOf(failure.getMessage())).send().join();
		}
	}
}
