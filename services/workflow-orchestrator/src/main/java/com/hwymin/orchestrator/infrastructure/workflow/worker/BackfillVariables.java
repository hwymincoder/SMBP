package com.hwymin.orchestrator.infrastructure.workflow.worker;

import io.camunda.client.api.response.ActivatedJob;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

final class BackfillVariables {

	static final String CANDIDATES_FOR_USER = "candidatesForUser";
	static final String CANDIDATES_FOR_FRIEND = "candidatesForFriend";

	private BackfillVariables() {
	}

	static UUID uuid(ActivatedJob job, String name) {
		return UUID.fromString((String) job.getVariable(name));
	}

	@SuppressWarnings("unchecked")
	static List<Map<String, Object>> candidates(ActivatedJob job, String name) {
		return (List<Map<String, Object>>) job.getVariable(name);
	}

	static List<String> allPostIds(ActivatedJob job) {
		List<String> ids = new ArrayList<>();
		candidates(job, CANDIDATES_FOR_USER).forEach(c -> ids.add((String) c.get("postId")));
		candidates(job, CANDIDATES_FOR_FRIEND).forEach(c -> ids.add((String) c.get("postId")));
		return ids;
	}
}
