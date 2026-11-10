package com.hwymin.feed.infrastructure.client;

import com.hwymin.feed.domain.port.PostCatalog;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Component
class PostServiceClient implements PostCatalog {

	record BatchResponse(List<Post> posts) {
	}

	private final RestClient postRestClient;

	PostServiceClient(RestClient postRestClient) {
		this.postRestClient = postRestClient;
	}

	@Override
	public List<Post> batch(Collection<UUID> postIds) {
		return postRestClient.post().uri("/internal/posts/batch").body(Map.of("postIds", postIds)).retrieve()
				.body(BatchResponse.class).posts();
	}
}
