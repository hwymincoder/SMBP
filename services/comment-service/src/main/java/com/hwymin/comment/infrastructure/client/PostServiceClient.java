package com.hwymin.comment.infrastructure.client;

import com.hwymin.comment.application.exception.PostUnavailableException;
import com.hwymin.comment.domain.port.PostLookup;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.Optional;
import java.util.UUID;

@Component
class PostServiceClient implements PostLookup {

	private final RestClient postRestClient;

	PostServiceClient(RestClient postRestClient) {
		this.postRestClient = postRestClient;
	}

	@Override
	public Optional<PostInfo> find(UUID postId, UUID viewerId) {
		try {
			return Optional.ofNullable(postRestClient.get()
					.uri(uri -> uri.path("/internal/posts/{id}").queryParam("viewerId", viewerId).build(postId))
					.retrieve().body(PostInfo.class));
		}
		catch (HttpClientErrorException.NotFound ex) {
			return Optional.empty();
		}
		catch (RestClientException ex) {
			throw new PostUnavailableException();
		}
	}
}
