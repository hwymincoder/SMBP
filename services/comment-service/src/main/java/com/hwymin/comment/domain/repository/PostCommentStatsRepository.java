package com.hwymin.comment.domain.repository;

import com.hwymin.comment.domain.entity.PostCommentStats;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

public interface PostCommentStatsRepository extends JpaRepository<PostCommentStats, UUID> {

	/** Bình luận đầu tiên của bài viết thì tạo dòng, các lần sau cộng dồn. Nguyên tử, an toàn khi gọi đồng thời. */
	@Modifying
	@Query(value = """
			INSERT INTO post_comment_stats (post_id, comment_count, updated_at) VALUES (:postId, 1, now())
			ON CONFLICT (post_id) DO UPDATE
			SET comment_count = post_comment_stats.comment_count + 1, updated_at = now()
			""", nativeQuery = true)
	void increment(@Param("postId") UUID postId);

	/** GREATEST giữ số đếm không âm; CHECK (comment_count >= 0) trong V1 là lưới an toàn cuối. */
	@Modifying
	@Query(value = """
			UPDATE post_comment_stats SET comment_count = GREATEST(comment_count - 1, 0), updated_at = now()
			WHERE post_id = :postId
			""", nativeQuery = true)
	void decrement(@Param("postId") UUID postId);
}
