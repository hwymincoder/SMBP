package com.hwymin.post.domain.repository;

import com.hwymin.post.domain.entity.Post;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface PostRepository extends JpaRepository<Post, UUID> {

	/** Chỉ lấy id (không kéo cả nội dung bài viết): người gọi chỉ cần danh sách id để ghi vào feed. */
	@Query("select p.id from Post p where p.authorId = :authorId order by p.createdAt desc, p.id desc")
	List<UUID> findRecentIdsByAuthor(@Param("authorId") UUID authorId, Pageable pageable);
}
