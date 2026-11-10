package com.hwymin.orchestrator.infrastructure.workflow.worker;

import com.hwymin.orchestrator.config.BackfillProperties;
import com.hwymin.orchestrator.infrastructure.client.InteractionServiceClient;
import io.camunda.client.annotation.JobWorker;
import io.camunda.client.api.response.ActivatedJob;
import io.camunda.client.api.worker.JobClient;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;

@Component
public class FetchReactionSignalsWorker {

	private static final Map<String, Object> ZERO = Map.of("reactionSignals",
			Map.of("counts", Map.of(), "userAffinity", 0, "friendAffinity", 0));

	private final InteractionServiceClient interactions;
	private final BackfillProperties properties;
	private final SignalCompletion completion;

	public FetchReactionSignalsWorker(InteractionServiceClient interactions, BackfillProperties properties,
			SignalCompletion completion) {
		this.interactions = interactions;
		this.properties = properties;
		this.completion = completion;
	}

	@JobWorker(type = "fetch-reaction-signals", autoComplete = false)
	public void handle(JobClient client, ActivatedJob job) {
		Map<String, Object> variables;
		try {
			UUID userId = BackfillVariables.uuid(job, "userId");
			UUID friendId = BackfillVariables.uuid(job, "friendId");
			variables = Map.of("reactionSignals", Map.of(
					"counts", interactions.reactionCounts(BackfillVariables.allPostIds(job)),
					"userAffinity", interactions.affinity(userId, friendId, properties.affinityDays()),
					"friendAffinity", interactions.affinity(friendId, userId, properties.affinityDays())));
		}
		catch (Exception ex) {
			completion.onFailure(client, job, ex, ZERO);
			return;
		}
		client.newCompleteCommand(job).variables(variables).send().join();
	}
}
