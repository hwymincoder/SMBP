package com.hwymin.orchestrator.infrastructure.workflow.worker;

import com.hwymin.orchestrator.infrastructure.client.FeedServiceClient;
import com.hwymin.orchestrator.infrastructure.workflow.JobFailureHandler;
import io.camunda.client.annotation.JobWorker;
import io.camunda.client.api.response.ActivatedJob;
import io.camunda.client.api.worker.JobClient;
import org.springframework.stereotype.Component;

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
			feed.confirm(BackfillVariables.uuid(job, "userId"), BackfillVariables.uuid(job, "friendId"),
					job.getProcessInstanceKey());
		}
		catch (Exception ex) {
			failures.handle(client, job, ex);
			return;
		}
		client.newCompleteCommand(job).send().join();
	}
}
