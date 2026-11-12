package com.hwymin.post.application.usecase;

import com.hwymin.messaging.outbox.OutboxRecorder;
import com.hwymin.post.application.exception.ServiceException;
import com.hwymin.post.domain.entity.Post;
import com.hwymin.post.domain.event.PostDeletedPayload;
import com.hwymin.post.domain.repository.PostRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
public class DeletePostUseCase {

		static final String POST_DELETED = "post.post.deleted.v1";

		private final PostRepository posts;
		private final OutboxRecorder outbox;

		public DeletePostUseCase(PostRepository posts, OutboxRecorder outbox) {
			this.posts = posts;
			this.outbox = outbox;
		}

		@Transactional
		public void delete(UUID postId, UUID userId) {
			Post post = posts.findById(postId).filter(Post::isActive).orElseThrow(ServiceException::postNotFound);
			if (!post.isAuthor(userId)) {
				throw ServiceException.forbidden("NOT_POST_AUTHOR", "only the author can delete this post");
			}
			post.softDelete();
			outbox.record("post", postId.toString(), POST_DELETED, post.getAuthorId().toString(),
					new PostDeletedPayload(postId, post.getAuthorId(), Instant.now()));
		}
}
