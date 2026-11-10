package com.hwymin.orchestrator.infrastructure.workflow.worker;

import com.hwymin.orchestrator.config.BackfillProperties;
import com.hwymin.orchestrator.infrastructure.client.PostServiceClient;
import com.hwymin.orchestrator.infrastructure.workflow.JobFailureHandler;
import io.camunda.client.annotation.JobWorker;
import io.camunda.client.api.response.ActivatedJob;
import io.camunda.client.api.worker.JobClient;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Component
public class FetchCandidatePostsWorker {

	private final PostServiceClient posts;
	private final BackfillProperties properties;
	private final JobFailureHandler failures;

	public FetchCandidatePostsWorker(PostServiceClient posts, BackfillProperties properties,
			JobFailureHandler failures) {
		this.posts = posts;
		this.properties = properties;
		this.failures = failures;
	}

	@JobWorker(type = "fetch-candidate-posts", autoComplete = false)
	public void handle(JobClient client, ActivatedJob job) {
		Map<String, Object> variables;
		try {
			variables = Map.of(BackfillVariables.CANDIDATES_FOR_USER, fetch(BackfillVariables.uuid(job, "friendId")),
					BackfillVariables.CANDIDATES_FOR_FRIEND, fetch(BackfillVariables.uuid(job, "userId")),
					"rankedAt", Instant.now().toString());
		}
		catch (Exception ex) {
			failures.handle(client, job, ex);
			return;
		}
		client.newCompleteCommand(job).variables(variables).send().join();
	}

	private List<Map<String, String>> fetch(UUID authorId) {
		return posts.candidates(authorId, properties.sinceDays(), properties.candidateLimit()).stream()
				.map(c -> Map.of("postId", c.postId().toString(), "createdAt", c.createdAt().toString())).toList();
	}
}
