package com.hwymin.interaction.infrastructure.client;

import com.hwymin.interaction.application.exception.ServiceException;
import com.hwymin.interaction.domain.entity.TargetType;
import com.hwymin.interaction.domain.port.TargetLookup;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.Optional;
import java.util.UUID;

@Component
class TargetServiceClient implements TargetLookup {

	record PostInfo(UUID authorId, boolean viewable) {
	}

	record CommentInfo(UUID authorId) {
	}

	private final RestClient postRestClient;
	private final RestClient commentRestClient;

	TargetServiceClient(RestClient postRestClient, RestClient commentRestClient) {
		this.postRestClient = postRestClient;
		this.commentRestClient = commentRestClient;
	}

	@Override
	public Optional<UUID> ownerOf(TargetType type, UUID targetId, UUID viewerId) {
		try {
			if (type == TargetType.POST) {
				PostInfo post = postRestClient.get()
						.uri(uri -> uri.path("/internal/posts/{id}").queryParam("viewerId", viewerId).build(targetId))
						.retrieve().body(PostInfo.class);
				return post.viewable() ? Optional.of(post.authorId()) : Optional.empty();
			}
			return Optional.of(commentRestClient.get().uri("/internal/comments/{id}", targetId).retrieve()
					.body(CommentInfo.class).authorId());
		}
		catch (HttpClientErrorException.NotFound ex) {
			return Optional.empty();
		}
		catch (RestClientException ex) {
			throw new ServiceException(503, "DEPENDENCY_UNAVAILABLE", "target service is unavailable");
		}
	}
}
