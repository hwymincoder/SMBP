package com.hwymin.post.application.usecase;

import com.hwymin.post.application.exception.ServiceException;
import com.hwymin.post.domain.entity.Media;
import com.hwymin.post.domain.entity.Story;
import com.hwymin.post.domain.entity.StoryMedia;
import com.hwymin.post.domain.entity.Visibility;
import com.hwymin.post.domain.port.RelationshipPort;
import com.hwymin.post.domain.repository.MediaRepository;
import com.hwymin.post.domain.repository.StoryMediaRepository;
import com.hwymin.post.domain.repository.StoryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class StoryUseCase {

		private static final int MAX_CAPTION = 500;

		private final StoryRepository stories;
		private final StoryMediaRepository storyMedia;
		private final MediaRepository media;
		private final PostMediaAttacher attacher;
		private final RelationshipPort relationships;

		public StoryUseCase(StoryRepository stories, StoryMediaRepository storyMedia, MediaRepository media,
				PostMediaAttacher attacher, RelationshipPort relationships) {
			this.stories = stories;
			this.storyMedia = storyMedia;
			this.media = media;
			this.attacher = attacher;
			this.relationships = relationships;
		}

		@Transactional
		public StoryDetails create(UUID authorId, String caption, UUID mediaId, String visibility) {
			if (mediaId == null) {
				throw ServiceException.badRequest("mediaId is required");
			}
			if (caption != null && caption.length() > MAX_CAPTION) {
				throw ServiceException.badRequest("caption must be at most " + MAX_CAPTION + " characters");
			}
			Visibility level = PostInput.visibility(visibility, Visibility.FRIENDS);
			if (level == Visibility.PRIVATE) {
				throw ServiceException.badRequest("story visibility must be PUBLIC or FRIENDS");
			}
			Media item = attacher.requireOwned(mediaId, authorId);
			attacher.requireUnused(mediaId);
			Story story = stories.save(new Story(authorId, caption, level));
			storyMedia.save(new StoryMedia(story.getId(), mediaId, item.getMediaType()));
			return new StoryDetails(story, item);
		}

		@Transactional(readOnly = true)
		public List<StoryDetails> activeForViewer(UUID viewerId) {
			List<UUID> authors = new ArrayList<>(relationships.friendIds(viewerId));
			authors.add(viewerId);
			List<Story> active = stories.findActive(authors, Instant.now());
			if (active.isEmpty()) {
				return List.of();
			}
			Map<UUID, UUID> mediaByStory = storyMedia.findByStoryIdIn(active.stream().map(Story::getId).toList()).stream()
					.collect(Collectors.toMap(StoryMedia::getStoryId, StoryMedia::getMediaId));
			Map<UUID, Media> mediaById = media.findAllById(mediaByStory.values()).stream()
					.collect(Collectors.toMap(Media::getId, Function.identity()));
			return active.stream().map(s -> new StoryDetails(s, mediaById.get(mediaByStory.get(s.getId())))).toList();
		}

		@Transactional
		public void delete(UUID storyId, UUID userId) {
			Story story = stories.findById(storyId).filter(s -> !s.isDeleted())
					.orElseThrow(ServiceException::storyNotFound);
			if (!story.isAuthor(userId)) {
				throw ServiceException.forbidden("NOT_STORY_AUTHOR", "only the author can delete this story");
			}
			story.softDelete();
		}
}
