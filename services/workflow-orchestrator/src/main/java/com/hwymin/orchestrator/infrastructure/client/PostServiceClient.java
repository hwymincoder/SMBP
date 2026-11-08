package com.hwymin.orchestrator.infrastructure.client;

import org.springframework.web.client.RestClient;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public class PostServiceClient {

	public record Candidate(UUID postId, Instant createdAt) {
	}

	record CandidatesResponse(List<Candidate> candidates) {
	}

	private final RestClient rest;

	public PostServiceClient(RestClient rest) {
		this.rest = rest;
	}

	public List<Candidate> candidates(UUID authorId, int sinceDays, int limit) {
		CandidatesResponse response = ServiceCalls.call("post-service", () -> rest.get()
				.uri(uri -> uri.path("/internal/posts/backfill/candidates").queryParam("authorId", authorId)
						.queryParam("sinceDays", sinceDays).queryParam("limit", limit).build())
				.retrieve()
				.onStatus(status -> status.isError(), (request, result) -> {
					throw ServiceCalls.failureFor("post-service", result, false);
				})
				.body(CandidatesResponse.class));
		return response.candidates();
	}
}
