package com.hwymin.comment.application.usecase;

import com.hwymin.comment.domain.repository.CommentRepository;
import com.hwymin.comment.domain.repository.PostCommentStatsRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class PostDeletedUseCase {

	private final CommentRepository comments;
	private final PostCommentStatsRepository stats;

	public PostDeletedUseCase(CommentRepository comments, PostCommentStatsRepository stats) {
		this.comments = comments;
		this.stats = stats;
	}

	@Transactional
	public void onPostDeleted(UUID postId) {
		comments.softDeleteByPost(postId);
		stats.deleteById(postId);
	}
}
