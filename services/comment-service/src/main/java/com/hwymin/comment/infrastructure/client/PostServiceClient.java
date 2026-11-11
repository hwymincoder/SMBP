package com.hwymin.comment.infrastructure.client;

import com.hwymin.comment.application.exception.PostUnavailableException;
import com.hwymin.comment.domain.port.PostLookup;
import feign.FeignException;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

/**
 * Adapter from the {@link PostLookup} port to post-service, over OpenFeign. 404 means "no such post" (empty);
 * any other failure (connection refused, timeout, other non-2xx, unreadable body) becomes
 * {@link PostUnavailableException} (503), the same contract as the previous RestClient version.
 */
@Component
class PostServiceClient implements PostLookup {

	private final PostFeignClient posts;

	PostServiceClient(PostFeignClient posts) {
		this.posts = posts;
	}

	@Override
	public Optional<PostInfo> find(UUID postId, UUID viewerId) {
		try {
			return Optional.ofNullable(posts.post(postId, viewerId));
		}
		catch (FeignException.NotFound ex) {
			return Optional.empty();
		}
		catch (FeignException ex) {
			throw new PostUnavailableException();
		}
	}
}
