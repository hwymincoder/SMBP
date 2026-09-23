package com.hwymin.orchestrator.infrastructure.workflow.worker;

import com.hwymin.orchestrator.infrastructure.client.FeedServiceClient;
import com.hwymin.orchestrator.infrastructure.workflow.JobFailureHandler;
import io.camunda.client.annotation.JobWorker;
import io.camunda.client.api.response.ActivatedJob;
import io.camunda.client.api.worker.JobClient;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Service task "bulk-insert-feed", có compensation boundary event trong BPMN (handler: "delete-feed-entries").
 * Đây là bước tạo dữ liệu, nên là bước mà compensation sẽ hoàn tác nếu một bước SAU nó thất bại vì nghiệp vụ.
 */
@Component
public class BulkInsertFeedWorker {

	private final FeedServiceClient feed;
	private final JobFailureHandler failures;

	public BulkInsertFeedWorker(FeedServiceClient feed, JobFailureHandler failures) {
		this.feed = feed;
		this.failures = failures;
	}

	@JobWorker(type = "bulk-insert-feed", autoComplete = false)
	public void handle(JobClient client, ActivatedJob job) {
		FeedServiceClient.BulkInsertResult result;
		try {
			UUID userId = UUID.fromString((String) job.getVariable("userId"));
			UUID friendId = UUID.fromString((String) job.getVariable("friendId"));
			@SuppressWarnings("unchecked")
			List<String> postIds = (List<String>) job.getVariable("postIds");
			// workflowKey = key của process instance. Cùng một giá trị ở mọi lần Zeebe giao lại job, nên gọi lại an toàn
			// (INSERT ... ON CONFLICT DO NOTHING), và compensation dùng đúng key này để tìm lại các dòng đã tạo.
			result = feed.bulkInsert(userId, friendId, postIds.stream().map(UUID::fromString).toList(),
					job.getProcessInstanceKey());
		}
		catch (Exception ex) {
			failures.handle(client, job, ex);
			return;
		}
		// inserted/skipped ghi vào biến của process instance: skipped > 0 nghĩa là có dòng đã tồn tại từ trước (fan-out).
		client.newCompleteCommand(job).variables(Map.of("inserted", result.inserted(), "skipped", result.skipped()))
				.send().join();
	}
}
