package com.hwymin.orchestrator.infrastructure.workflow.worker;

import com.hwymin.orchestrator.infrastructure.client.FriendServiceClient;
import io.camunda.client.annotation.JobWorker;
import io.camunda.client.api.response.ActivatedJob;
import io.camunda.client.api.worker.JobClient;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class FetchMutualFriendsWorker {

	private final FriendServiceClient friends;
	private final SignalCompletion completion;

	public FetchMutualFriendsWorker(FriendServiceClient friends, SignalCompletion completion) {
		this.friends = friends;
		this.completion = completion;
	}

	@JobWorker(type = "fetch-mutual-friends", autoComplete = false)
	public void handle(JobClient client, ActivatedJob job) {
		long mutual;
		try {
			mutual = friends.mutualFriends(BackfillVariables.uuid(job, "userId"), BackfillVariables.uuid(job, "friendId"));
		}
		catch (Exception ex) {
			completion.onFailure(client, job, ex, Map.of("mutualFriends", 0));
			return;
		}
		client.newCompleteCommand(job).variables(Map.of("mutualFriends", mutual)).send().join();
	}
}
