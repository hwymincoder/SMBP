package com.hwymin.interaction.infrastructure.client;

import com.hwymin.interaction.application.exception.ServiceException;
import com.hwymin.interaction.domain.entity.TargetType;
import com.hwymin.interaction.domain.port.TargetLookup;
import feign.FeignException;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

/**
 * Adapter from the {@link TargetLookup} port to post-service and comment-service, over OpenFeign. 404 means the
 * target does not exist (empty); any other failure becomes {@code 503 DEPENDENCY_UNAVAILABLE}, as before.
 */
@Component
class TargetServiceClient implements TargetLookup {

	private final PostFeignClient posts;
	private final CommentFeignClient comments;

	TargetServiceClient(PostFeignClient posts, CommentFeignClient comments) {
		this.posts = posts;
		this.comments = comments;
	}

	@Override
	public Optional<UUID> ownerOf(TargetType type, UUID targetId, UUID viewerId) {
		try {
			if (type == TargetType.POST) {
				PostFeignClient.PostInfo post = posts.post(targetId, viewerId);
				if (post == null) {
					throw unavailable();
				}
				return post.viewable() ? Optional.of(post.authorId()) : Optional.empty();
			}
			CommentFeignClient.CommentInfo comment = comments.comment(targetId);
			if (comment == null) {
				throw unavailable();
			}
			return Optional.of(comment.authorId());
		}
		catch (FeignException.NotFound ex) {
			return Optional.empty();
		}
		catch (FeignException ex) {
			throw unavailable();
		}
	}

	private static ServiceException unavailable() {
		return new ServiceException(503, "DEPENDENCY_UNAVAILABLE", "target service is unavailable");
	}
}
