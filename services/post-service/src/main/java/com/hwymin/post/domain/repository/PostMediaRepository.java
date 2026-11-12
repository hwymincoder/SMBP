package com.hwymin.post.domain.repository;

import com.hwymin.post.domain.entity.PostMedia;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface PostMediaRepository extends JpaRepository<PostMedia, UUID> {

		List<PostMedia> findByPostIdInOrderByPostIdAscDisplayOrderAsc(Collection<UUID> postIds);

		boolean existsByMediaId(UUID mediaId);

		@Modifying
		@Query("delete from PostMedia m where m.postId = :postId")
		void deleteByPostId(@Param("postId") UUID postId);
}
