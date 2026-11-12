package com.hwymin.post.application.usecase;

import com.hwymin.messaging.outbox.OutboxRecorder;
import com.hwymin.post.application.exception.ServiceException;
import com.hwymin.post.domain.entity.Post;
import com.hwymin.post.domain.event.PostUpdatedPayload;
import com.hwymin.post.domain.repository.PostMediaRepository;
import com.hwymin.post.domain.repository.PostRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class UpdatePostUseCase {

		static final String POST_UPDATED = "post.post.updated.v1";

		private final PostRepository posts;
		private final PostMediaRepository postMedia;
		private final PostMediaAttacher attacher;
		private final PostAssembler assembler;
		private final OutboxRecorder outbox;

		public UpdatePostUseCase(PostRepository posts, PostMediaRepository postMedia, PostMediaAttacher attacher,
				PostAssembler assembler, OutboxRecorder outbox) {
			this.posts = posts;
			this.postMedia = postMedia;
			this.attacher = attacher;
			this.assembler = assembler;
			this.outbox = outbox;
		}

		@Transactional
		public PostDetails update(UUID postId, UUID userId, String content, String visibility, List<UUID> mediaIds) {
			Post post = posts.findById(postId).filter(Post::isActive).orElseThrow(ServiceException::postNotFound);
			if (!post.isAuthor(userId)) {
				throw ServiceException.forbidden("NOT_POST_AUTHOR", "only the author can change this post");
			}
			boolean hasMedia = mediaIds != null ? !mediaIds.isEmpty()
					: !assembler.details(post).media().isEmpty();
			post.update(PostInput.content(content, hasMedia), PostInput.visibility(visibility, post.getVisibility()));
			if (mediaIds != null) {
				postMedia.deleteByPostId(postId);
				postMedia.flush();
				attacher.attach(postId, userId, mediaIds);
			}
			PostDetails details = assembler.details(post);
			outbox.record("post", postId.toString(), POST_UPDATED, post.getAuthorId().toString(),
					new PostUpdatedPayload(postId, post.getAuthorId(), post.getVisibility().name(), post.getCreatedAt(),
							post.getUpdatedAt(), post.getContent(), details.media().size()));
			return details;
		}
}
