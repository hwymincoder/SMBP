package com.hwymin.post.domain.repository;

import com.hwymin.post.domain.entity.StoryMedia;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface StoryMediaRepository extends JpaRepository<StoryMedia, UUID> {

		List<StoryMedia> findByStoryIdIn(Collection<UUID> storyIds);

		boolean existsByMediaId(UUID mediaId);
}
