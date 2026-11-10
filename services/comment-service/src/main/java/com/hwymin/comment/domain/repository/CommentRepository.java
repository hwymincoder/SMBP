package com.hwymin.comment.domain.repository;

import com.hwymin.comment.domain.entity.Comment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Các truy vấn danh sách là SQL gốc vì cần so sánh theo bộ "(created_at, id) > (?, ?)" của Postgres: đi thẳng vào
 * index trong V2__cursor_indexes.sql và đúng cả khi nhiều bình luận trùng created_at. Mỗi danh sách có hai biến thể
 * (trang đầu / trang sau) thay vì một câu với tham số NULL, vì tham số NULL không có kiểu trong SQL gốc.
 */
public interface CommentRepository extends JpaRepository<Comment, UUID> {

	/**
	 * Bình luận gốc đã xoá vẫn hiện (dạng placeholder) khi còn reply, để không mất luồng trả lời; hết reply thì ẩn.
	 */
	String VISIBLE_ROOT = "post_id = :postId AND parent_id IS NULL AND (is_deleted = false OR reply_count > 0)";

	/** Reply không có con (chỉ một cấp) nên reply đã xoá thì ẩn luôn. */
	String VISIBLE_REPLY = "parent_id = :parentId AND is_deleted = false";

	@Query(value = "SELECT * FROM comments WHERE " + VISIBLE_ROOT
			+ " ORDER BY created_at, id LIMIT :limit", nativeQuery = true)
	List<Comment> findRootsFirstPage(@Param("postId") UUID postId, @Param("limit") int limit);

	@Query(value = "SELECT * FROM comments WHERE " + VISIBLE_ROOT
			+ " AND (created_at, id) > (:afterCreatedAt, :afterId) ORDER BY created_at, id LIMIT :limit",
			nativeQuery = true)
	List<Comment> findRootsAfter(@Param("postId") UUID postId, @Param("afterCreatedAt") Instant afterCreatedAt,
			@Param("afterId") UUID afterId, @Param("limit") int limit);

	@Query(value = "SELECT * FROM comments WHERE " + VISIBLE_REPLY
			+ " ORDER BY created_at, id LIMIT :limit", nativeQuery = true)
	List<Comment> findRepliesFirstPage(@Param("parentId") UUID parentId, @Param("limit") int limit);

	@Query(value = "SELECT * FROM comments WHERE " + VISIBLE_REPLY
			+ " AND (created_at, id) > (:afterCreatedAt, :afterId) ORDER BY created_at, id LIMIT :limit",
			nativeQuery = true)
	List<Comment> findRepliesAfter(@Param("parentId") UUID parentId, @Param("afterCreatedAt") Instant afterCreatedAt,
			@Param("afterId") UUID afterId, @Param("limit") int limit);

	@Modifying
	@Query(value = """
			UPDATE comments SET is_deleted = true, delete_reason = 'POST_DELETED', deleted_at = now(), updated_at = now()
			WHERE post_id = :postId AND is_deleted = false""", nativeQuery = true)
	void softDeleteByPost(@Param("postId") UUID postId);

	@Query("""
			select count(c) from Comment c
			where c.authorId = :userId and c.postAuthorId = :postAuthorId and c.createdAt >= :since and c.deleted = false""")
	long countAffinity(@Param("userId") UUID userId, @Param("postAuthorId") UUID postAuthorId,
			@Param("since") Instant since);

	/** Cộng/trừ ngay trong DB: hai reply đồng thời không đè lượt đếm của nhau như khi đọc-sửa-ghi qua entity. */
	@Modifying
	@Query(value = "UPDATE comments SET reply_count = reply_count + :delta WHERE id = :id", nativeQuery = true)
	void addToReplyCount(@Param("id") UUID id, @Param("delta") int delta);
}
