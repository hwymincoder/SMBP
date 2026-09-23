package com.hwymin.orchestrator.infrastructure.workflow.worker;

import com.hwymin.orchestrator.config.BackfillProperties;
import com.hwymin.orchestrator.infrastructure.client.PostServiceClient;
import com.hwymin.orchestrator.infrastructure.workflow.JobFailureHandler;
import io.camunda.client.annotation.JobWorker;
import io.camunda.client.api.response.ActivatedJob;
import io.camunda.client.api.worker.JobClient;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Service task "fetch-backfill-posts": lấy các post gần nhất của người bạn. Chỉ đọc nên không cần compensation. */
@Component
public class FetchBackfillPostsWorker {

	private final PostServiceClient posts;
	private final BackfillProperties properties;
	private final JobFailureHandler failures;

	public FetchBackfillPostsWorker(PostServiceClient posts, BackfillProperties properties, JobFailureHandler failures) {
		this.posts = posts;
		this.properties = properties;
		this.failures = failures;
	}

	// autoComplete=false: worker tự quyết định complete / failJob / throwError, không để SDK đoán từ ngoại lệ.
	@JobWorker(type = "fetch-backfill-posts", autoComplete = false)
	public void handle(JobClient client, ActivatedJob job) {
		List<String> postIds;
		try {
			UUID friendId = UUID.fromString((String) job.getVariable("friendId"));
			postIds = posts.recentPostIds(friendId, properties.fetchLimit()).stream().map(UUID::toString).toList();
		}
		catch (Exception ex) {
			failures.handle(client, job, ex);
			return;
		}
		client.newCompleteCommand(job).variables(Map.of("postIds", postIds)).send().join();
	}
}
