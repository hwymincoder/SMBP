package com.hwymin.post.application.usecase;

import com.hwymin.messaging.outbox.OutboxRecorder;
import com.hwymin.post.domain.entity.Post;
import com.hwymin.post.domain.entity.Visibility;
import com.hwymin.post.domain.event.PostCreatedPayload;
import com.hwymin.post.domain.repository.PostRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class CreatePostUseCase {

		static final String POST_CREATED = "post.post.created.v1";

		private final PostRepository posts;
		private final PostMediaAttacher attacher;
		private final PostAssembler assembler;
		private final OutboxRecorder outbox;

		public CreatePostUseCase(PostRepository posts, PostMediaAttacher attacher, PostAssembler assembler,
				OutboxRecorder outbox) {
			this.posts = posts;
			this.attacher = attacher;
			this.assembler = assembler;
			this.outbox = outbox;
		}

		@Transactional
		public PostDetails create(UUID authorId, String content, String visibility, List<UUID> mediaIds) {
			List<UUID> images = PostInput.orEmpty(mediaIds);
			Post post = posts.save(new Post(authorId, PostInput.content(content, !images.isEmpty()),
					PostInput.visibility(visibility, Visibility.PUBLIC)));
			attacher.attach(post.getId(), authorId, images);
			outbox.record("post", post.getId().toString(), POST_CREATED, authorId.toString(),
					new PostCreatedPayload(post.getId(), authorId, post.getContent(), post.getVisibility().name(),
							post.getCreatedAt(), images.size()));
			return assembler.details(post);
		}
}
