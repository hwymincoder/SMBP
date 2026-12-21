package com.hwymin.post.domain.repository;

import com.hwymin.post.domain.entity.Post;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface PostRepository extends JpaRepository<Post, UUID> {

		@Query(value = """
				SELECT * FROM post WHERE author_id = :authorId AND status = 'ACTIVE' AND visibility IN (:visibilities)
				ORDER BY created_at DESC, id DESC LIMIT :limit""", nativeQuery = true)
		List<Post> findByAuthorFirstPage(@Param("authorId") UUID authorId,
				@Param("visibilities") Collection<String> visibilities, @Param("limit") int limit);

		@Query(value = """
				SELECT * FROM post WHERE author_id = :authorId AND status = 'ACTIVE' AND visibility IN (:visibilities)
				AND (created_at, id) < (:beforeCreatedAt, :beforeId)
				ORDER BY created_at DESC, id DESC LIMIT :limit""", nativeQuery = true)
		List<Post> findByAuthorAfter(@Param("authorId") UUID authorId,
				@Param("visibilities") Collection<String> visibilities, @Param("beforeCreatedAt") Instant beforeCreatedAt,
				@Param("beforeId") UUID beforeId, @Param("limit") int limit);

		@Query(value = """
				SELECT * FROM post WHERE author_id IN (:authorIds) AND status = 'ACTIVE'
				AND (visibility <> 'PRIVATE' OR author_id = :viewerId)
				ORDER BY created_at DESC, id DESC LIMIT :limit""", nativeQuery = true)
		List<Post> findFeedFirstPage(@Param("authorIds") Collection<UUID> authorIds, @Param("viewerId") UUID viewerId,
				@Param("limit") int limit);

		@Query(value = """
				SELECT * FROM post WHERE author_id IN (:authorIds) AND status = 'ACTIVE'
				AND (visibility <> 'PRIVATE' OR author_id = :viewerId)
				AND (created_at, id) < (:beforeCreatedAt, :beforeId)
				ORDER BY created_at DESC, id DESC LIMIT :limit""", nativeQuery = true)
		List<Post> findFeedAfter(@Param("authorIds") Collection<UUID> authorIds, @Param("viewerId") UUID viewerId,
				@Param("beforeCreatedAt") Instant beforeCreatedAt, @Param("beforeId") UUID beforeId,
				@Param("limit") int limit);

		@Query(value = """
				SELECT * FROM post WHERE author_id = :authorId AND status = 'ACTIVE' AND visibility <> 'PRIVATE'
				AND created_at >= :since ORDER BY created_at DESC, id DESC LIMIT :limit""", nativeQuery = true)
		List<Post> findCandidates(@Param("authorId") UUID authorId, @Param("since") Instant since,
				@Param("limit") int limit);
}
