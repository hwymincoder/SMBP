package com.hwymin.orchestrator.infrastructure.workflow.worker;

import com.hwymin.orchestrator.infrastructure.client.FeedServiceClient;
import com.hwymin.orchestrator.infrastructure.workflow.JobFailureHandler;
import io.camunda.client.annotation.JobWorker;
import io.camunda.client.api.response.ActivatedJob;
import io.camunda.client.api.worker.JobClient;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Compensation handler "delete-feed-entries" của bulk-insert-feed. Zeebe chạy nó khi compensation được kích hoạt, và
 * chỉ với bulk-insert-feed đã hoàn tất. Xoá THEO workflowKey (key của process instance), không theo userId: chỉ hoàn
 * tác đúng những dòng workflow này đã tạo, dòng có từ fan-out của slice A vẫn còn nguyên (xem FeedBackfillJdbcRepository).
 */
@Component
public class DeleteFeedEntriesWorker {

	private final FeedServiceClient feed;
	private final JobFailureHandler failures;

	public DeleteFeedEntriesWorker(FeedServiceClient feed, JobFailureHandler failures) {
		this.feed = feed;
		this.failures = failures;
	}

	@JobWorker(type = "delete-feed-entries", autoComplete = false)
	public void handle(JobClient client, ActivatedJob job) {
		int deleted;
		try {
			deleted = feed.deleteEntries(job.getProcessInstanceKey());
		}
		catch (Exception ex) {
			failures.handle(client, job, ex);
			return;
		}
		client.newCompleteCommand(job).variables(Map.of("deleted", deleted)).send().join();
	}
}
