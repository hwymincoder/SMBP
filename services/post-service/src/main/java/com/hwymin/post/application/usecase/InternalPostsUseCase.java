package com.hwymin.post.application.usecase;

import com.hwymin.post.domain.entity.Post;
import com.hwymin.post.domain.repository.PostRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class InternalPostsUseCase {

		public record PostAccessInfo(UUID postId, UUID authorId, boolean viewable) {
		}

		private final PostRepository posts;
		private final PostAccess access;
		private final PostAssembler assembler;

		public InternalPostsUseCase(PostRepository posts, PostAccess access, PostAssembler assembler) {
			this.posts = posts;
			this.access = access;
			this.assembler = assembler;
		}

		@Transactional(readOnly = true)
		public List<Post> candidates(UUID authorId, int sinceDays, int limit) {
			return posts.findCandidates(authorId, Instant.now().minus(Duration.ofDays(sinceDays)), limit);
		}

		@Transactional(readOnly = true)
		public List<PostDetails> batch(Collection<UUID> postIds) {
			return assembler.details(posts.findAllById(postIds).stream().filter(Post::isActive).toList());
		}

		@Transactional(readOnly = true)
		public Optional<PostAccessInfo> accessInfo(UUID postId, UUID viewerId) {
			return posts.findById(postId).filter(Post::isActive)
					.map(post -> new PostAccessInfo(post.getId(), post.getAuthorId(),
							viewerId == null || access.canView(post, viewerId)));
		}
}
