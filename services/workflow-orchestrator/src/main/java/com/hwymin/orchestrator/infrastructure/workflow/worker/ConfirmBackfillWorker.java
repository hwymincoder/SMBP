package com.hwymin.orchestrator.infrastructure.workflow.worker;

import com.hwymin.orchestrator.infrastructure.client.FeedServiceClient;
import com.hwymin.orchestrator.infrastructure.workflow.JobFailureHandler;
import io.camunda.client.annotation.JobWorker;
import io.camunda.client.api.response.ActivatedJob;
import io.camunda.client.api.worker.JobClient;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Service task "confirm-backfill": kiểm tra nghiệp vụ sau khi đã chèn (user có bị khoá không). Nếu bị khoá, feed-service
 * trả 409 và JobFailureHandler chuyển thành throwError; error boundary event trong BPMN bắt lấy và kích hoạt compensation.
 * <p>
 * Bước này tách khỏi bulk-insert-feed có chủ đích: BPMN chỉ compensate activity ĐÃ HOÀN TẤT, nên nếu chính
 * bulk-insert-feed ném lỗi nghiệp vụ thì handler của nó không bao giờ chạy (đã kiểm chứng trên Zeebe 8.9.21).
 */
@Component
public class ConfirmBackfillWorker {

	private final FeedServiceClient feed;
	private final JobFailureHandler failures;

	public ConfirmBackfillWorker(FeedServiceClient feed, JobFailureHandler failures) {
		this.feed = feed;
		this.failures = failures;
	}

	@JobWorker(type = "confirm-backfill", autoComplete = false)
	public void handle(JobClient client, ActivatedJob job) {
		try {
			feed.confirm(UUID.fromString((String) job.getVariable("userId")), job.getProcessInstanceKey());
		}
		catch (Exception ex) {
			failures.handle(client, job, ex);
			return;
		}
		client.newCompleteCommand(job).send().join();
	}
}
