package com.hwymin.post.application.usecase;

import com.hwymin.post.application.exception.ServiceException;
import com.hwymin.post.domain.entity.Post;
import com.hwymin.post.domain.port.RelationshipPort;
import com.hwymin.post.domain.repository.PostRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class ReadPostsUseCase {

		private final PostRepository posts;
		private final PostAccess access;
		private final PostAssembler assembler;
		private final RelationshipPort relationships;

		public ReadPostsUseCase(PostRepository posts, PostAccess access, PostAssembler assembler,
				RelationshipPort relationships) {
			this.posts = posts;
			this.access = access;
			this.assembler = assembler;
			this.relationships = relationships;
		}

		@Transactional(readOnly = true)
		public PostDetails detail(UUID postId, UUID viewerId) {
			Post post = posts.findById(postId).orElseThrow(ServiceException::postNotFound);
			if (!access.canView(post, viewerId)) {
				throw ServiceException.postNotFound();
			}
			return assembler.details(post);
		}

		@Transactional(readOnly = true)
		public PostPage byAuthor(UUID authorId, UUID viewerId, String cursor, int limit) {
			List<String> levels = access.visibleLevels(authorId, viewerId);
			if (levels.isEmpty()) {
				return new PostPage(List.of(), null);
			}
			List<Post> rows;
			if (cursor == null) {
				rows = posts.findByAuthorFirstPage(authorId, levels, limit + 1);
			}
			else {
				PostCursor after = PostCursor.decode(cursor);
				rows = posts.findByAuthorAfter(authorId, levels, after.createdAt(), after.id(), limit + 1);
			}
			return assembler.page(rows, limit);
		}

		@Transactional(readOnly = true)
		public PostPage friendsFeed(UUID viewerId, String cursor, int limit) {
			List<UUID> authors = new ArrayList<>(relationships.friendIds(viewerId));
			authors.add(viewerId);
			List<Post> rows;
			if (cursor == null) {
				rows = posts.findFeedFirstPage(authors, viewerId, limit + 1);
			}
			else {
				PostCursor after = PostCursor.decode(cursor);
				rows = posts.findFeedAfter(authors, viewerId, after.createdAt(), after.id(), limit + 1);
			}
			return assembler.page(rows, limit);
		}
}
