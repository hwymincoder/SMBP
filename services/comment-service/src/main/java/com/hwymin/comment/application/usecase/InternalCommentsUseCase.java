package com.hwymin.comment.application.usecase;

import com.hwymin.comment.application.exception.CommentNotFoundException;
import com.hwymin.comment.domain.entity.Comment;
import com.hwymin.comment.domain.entity.PostCommentStats;
import com.hwymin.comment.domain.repository.CommentRepository;
import com.hwymin.comment.domain.repository.PostCommentStatsRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class InternalCommentsUseCase {

	private final CommentRepository comments;
	private final PostCommentStatsRepository stats;

	public InternalCommentsUseCase(CommentRepository comments, PostCommentStatsRepository stats) {
		this.comments = comments;
		this.stats = stats;
	}

	@Transactional(readOnly = true)
	public Comment activeComment(UUID commentId) {
		return comments.findById(commentId).filter(c -> !c.isDeleted()).orElseThrow(CommentNotFoundException::new);
	}

	@Transactional(readOnly = true)
	public Map<UUID, Integer> counts(Collection<UUID> postIds) {
		return stats.findAllById(postIds).stream()
				.collect(Collectors.toMap(PostCommentStats::getPostId, PostCommentStats::getCommentCount));
	}

	@Transactional(readOnly = true)
	public long affinity(UUID userId, UUID authorId, int days) {
		return comments.countAffinity(userId, authorId, Instant.now().minus(Duration.ofDays(days)));
	}
}
