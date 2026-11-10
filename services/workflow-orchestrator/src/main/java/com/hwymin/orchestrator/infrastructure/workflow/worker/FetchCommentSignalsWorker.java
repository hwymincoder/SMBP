package com.hwymin.orchestrator.infrastructure.workflow.worker;

import com.hwymin.orchestrator.config.BackfillProperties;
import com.hwymin.orchestrator.infrastructure.client.CommentServiceClient;
import io.camunda.client.annotation.JobWorker;
import io.camunda.client.api.response.ActivatedJob;
import io.camunda.client.api.worker.JobClient;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;

@Component
public class FetchCommentSignalsWorker {

	private static final Map<String, Object> ZERO = Map.of("commentSignals",
			Map.of("counts", Map.of(), "userAffinity", 0, "friendAffinity", 0));

	private final CommentServiceClient comments;
	private final BackfillProperties properties;
	private final SignalCompletion completion;

	public FetchCommentSignalsWorker(CommentServiceClient comments, BackfillProperties properties,
			SignalCompletion completion) {
		this.comments = comments;
		this.properties = properties;
		this.completion = completion;
	}

	@JobWorker(type = "fetch-comment-signals", autoComplete = false)
	public void handle(JobClient client, ActivatedJob job) {
		Map<String, Object> variables;
		try {
			UUID userId = BackfillVariables.uuid(job, "userId");
			UUID friendId = BackfillVariables.uuid(job, "friendId");
			variables = Map.of("commentSignals", Map.of(
					"counts", comments.commentCounts(BackfillVariables.allPostIds(job)),
					"userAffinity", comments.affinity(userId, friendId, properties.affinityDays()),
					"friendAffinity", comments.affinity(friendId, userId, properties.affinityDays())));
		}
		catch (Exception ex) {
			completion.onFailure(client, job, ex, ZERO);
			return;
		}
		client.newCompleteCommand(job).variables(variables).send().join();
	}
}
