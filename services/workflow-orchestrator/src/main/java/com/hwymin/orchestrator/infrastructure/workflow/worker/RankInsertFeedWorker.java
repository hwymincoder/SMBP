package com.hwymin.orchestrator.infrastructure.workflow.worker;

import com.hwymin.orchestrator.infrastructure.client.FeedServiceClient;
import com.hwymin.orchestrator.infrastructure.workflow.JobFailureHandler;
import io.camunda.client.annotation.JobWorker;
import io.camunda.client.api.response.ActivatedJob;
import io.camunda.client.api.worker.JobClient;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Component
public class RankInsertFeedWorker {

	private final FeedServiceClient feed;
	private final JobFailureHandler failures;

	public RankInsertFeedWorker(FeedServiceClient feed, JobFailureHandler failures) {
		this.feed = feed;
		this.failures = failures;
	}

	@JobWorker(type = "rank-insert-feed", autoComplete = false)
	public void handle(JobClient client, ActivatedJob job) {
		FeedServiceClient.BulkInsertResult result;
		try {
			result = feed.rankInsert(request(job));
		}
		catch (Exception ex) {
			failures.handle(client, job, ex);
			return;
		}
		client.newCompleteCommand(job).variables(Map.of("inserted", result.inserted(), "skipped", result.skipped()))
				.send().join();
	}

	@SuppressWarnings("unchecked")
	private static Map<String, Object> request(ActivatedJob job) {
		UUID userId = BackfillVariables.uuid(job, "userId");
		UUID friendId = BackfillVariables.uuid(job, "friendId");
		Map<String, Object> reactions = (Map<String, Object>) job.getVariable("reactionSignals");
		Map<String, Object> comments = (Map<String, Object>) job.getVariable("commentSignals");
		Map<String, Object> request = new HashMap<>();
		request.put("friendshipId", job.getVariablesAsMap().get("friendshipId"));
		request.put("triggerEventId", job.getVariable("correlationId"));
		request.put("userAId", userId);
		request.put("userBId", friendId);
		request.put("workflowKey", job.getProcessInstanceKey());
		request.put("rankedAt", job.getVariable("rankedAt"));
		request.put("mutualFriends", job.getVariable("mutualFriends"));
		request.put("directions", List.of(
				direction(userId, friendId, reactions.get("userAffinity"), comments.get("userAffinity"),
						BackfillVariables.candidates(job, BackfillVariables.CANDIDATES_FOR_USER), reactions, comments),
				direction(friendId, userId, reactions.get("friendAffinity"), comments.get("friendAffinity"),
						BackfillVariables.candidates(job, BackfillVariables.CANDIDATES_FOR_FRIEND), reactions, comments)));
		return request;
	}

	@SuppressWarnings("unchecked")
	private static Map<String, Object> direction(UUID userId, UUID authorId, Object reactionAffinity,
			Object commentAffinity, List<Map<String, Object>> candidates, Map<String, Object> reactions,
			Map<String, Object> comments) {
		Map<String, Object> reactionCounts = (Map<String, Object>) reactions.get("counts");
		Map<String, Object> commentCounts = (Map<String, Object>) comments.get("counts");
		return Map.of("userId", userId, "authorId", authorId, "reactionAffinity", reactionAffinity, "commentAffinity",
				commentAffinity, "candidates", candidates.stream().map(c -> {
					String postId = (String) c.get("postId");
					return Map.of("postId", postId, "createdAt", c.get("createdAt"), "reactions",
							reactionCounts.getOrDefault(postId, 0), "comments", commentCounts.getOrDefault(postId, 0));
				}).toList());
	}
}
