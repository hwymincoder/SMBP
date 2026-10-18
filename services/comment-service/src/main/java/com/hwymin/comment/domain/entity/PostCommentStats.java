package com.hwymin.comment.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/**
 * Số bình luận chưa bị xoá (gốc + reply) của một bài viết, để C-07 đọc một dòng thay vì COUNT(*). Chỉ đọc qua entity;
 * việc tăng/giảm là câu SQL nguyên tử trong PostCommentStatsRepository.
 */
@Entity
@Table(name = "post_comment_stats")
public class PostCommentStats {

	@Id
	@Column(name = "post_id")
	private UUID postId;

	@Column(name = "comment_count", nullable = false)
	private int commentCount;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	protected PostCommentStats() {
	}

	public UUID getPostId() {
		return postId;
	}

	public int getCommentCount() {
		return commentCount;
	}

	public Instant getUpdatedAt() {
		return updatedAt;
	}
}
