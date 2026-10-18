package com.hwymin.comment.application.usecase;

import com.hwymin.comment.domain.entity.PostCommentStats;
import com.hwymin.comment.domain.repository.PostCommentStatsRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/** C-07: số bình luận chưa bị xoá (gốc + reply) của bài viết. Bài viết chưa có bình luận nào thì 0. */
@Service
public class CountCommentsUseCase {

	private final PostCommentStatsRepository stats;

	public CountCommentsUseCase(PostCommentStatsRepository stats) {
		this.stats = stats;
	}

	@Transactional(readOnly = true)
	public int count(UUID postId) {
		return stats.findById(postId).map(PostCommentStats::getCommentCount).orElse(0);
	}
}
