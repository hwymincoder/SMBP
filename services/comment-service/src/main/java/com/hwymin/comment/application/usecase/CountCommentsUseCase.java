package com.hwymin.comment.application.usecase;

import com.hwymin.comment.application.exception.PostNotFoundException;
import com.hwymin.comment.domain.entity.PostCommentStats;
import com.hwymin.comment.domain.repository.PostCommentStatsRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * C-07: số bình luận chưa bị xoá (gốc + reply) của bài viết, chỉ cho người xem được bài viết. Bài viết chưa có bình
 * luận nào thì 0.
 */
@Service
public class CountCommentsUseCase {

	private final PostCommentStatsRepository stats;
	private final PostVisibility posts;

	CountCommentsUseCase(PostCommentStatsRepository stats, PostVisibility posts) {
		this.stats = stats;
		this.posts = posts;
	}

	@Transactional(readOnly = true)
	public int count(UUID postId, UUID viewerId) {
		posts.visibleTo(postId, viewerId).orElseThrow(PostNotFoundException::new);
		return stats.findById(postId).map(PostCommentStats::getCommentCount).orElse(0);
	}
}
