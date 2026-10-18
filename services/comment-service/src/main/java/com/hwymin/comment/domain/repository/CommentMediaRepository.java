package com.hwymin.comment.domain.repository;

import com.hwymin.comment.domain.entity.CommentMedia;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface CommentMediaRepository extends JpaRepository<CommentMedia, UUID> {

	/** Ảnh của cả một trang bình luận trong một câu truy vấn (tránh N+1). Khớp index comment_media_comment_idx. */
	List<CommentMedia> findByCommentIdInOrderBySortOrderAsc(Collection<UUID> commentIds);

	boolean existsByCommentId(UUID commentId);
}
