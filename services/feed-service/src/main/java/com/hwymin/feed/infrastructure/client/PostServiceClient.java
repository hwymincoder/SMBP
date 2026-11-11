package com.hwymin.feed.infrastructure.client;

import com.hwymin.feed.domain.port.PostCatalog;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

/**
 * Adapter from the {@link PostCatalog} port to post-service, over OpenFeign. Failures are not swallowed: a feign
 * exception reaches {@code FeedExceptionHandler}, which answers {@code 503 DEPENDENCY_UNAVAILABLE}.
 */
@Component
class PostServiceClient implements PostCatalog {

	private final PostFeignClient posts;

	PostServiceClient(PostFeignClient posts) {
		this.posts = posts;
	}

	@Override
	public List<Post> batch(Collection<UUID> postIds) {
		return posts.batch(new PostFeignClient.BatchRequest(postIds)).posts();
	}
}
