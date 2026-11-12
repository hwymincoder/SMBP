package com.hwymin.post.domain.repository;

import com.hwymin.post.domain.entity.Story;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface StoryRepository extends JpaRepository<Story, UUID> {

		@Query("""
				select s from Story s
				where s.authorId in :authorIds and s.deletedAt is null and s.expiresAt > :now
				order by s.createdAt desc""")
		List<Story> findActive(@Param("authorIds") Collection<UUID> authorIds, @Param("now") Instant now);
}
