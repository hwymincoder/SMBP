package com.hwymin.post.application.usecase;

import com.hwymin.post.application.exception.ServiceException;
import com.hwymin.post.domain.entity.Media;
import com.hwymin.post.domain.entity.PostMedia;
import com.hwymin.post.domain.repository.MediaRepository;
import com.hwymin.post.domain.repository.PostMediaRepository;
import com.hwymin.post.domain.repository.StoryMediaRepository;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;

@Component
class PostMediaAttacher {

		static final int MAX_IMAGES = 10;

		private final MediaRepository media;
		private final PostMediaRepository postMedia;
		private final StoryMediaRepository storyMedia;

		PostMediaAttacher(MediaRepository media, PostMediaRepository postMedia, StoryMediaRepository storyMedia) {
			this.media = media;
			this.postMedia = postMedia;
			this.storyMedia = storyMedia;
		}

		Media requireOwned(UUID mediaId, UUID ownerId) {
			Media item = media.findById(mediaId)
					.orElseThrow(() -> ServiceException.badRequest("media " + mediaId + " does not exist"));
			if (!item.getOwnerId().equals(ownerId)) {
				throw ServiceException.forbidden("NOT_MEDIA_OWNER", "media belongs to another user");
			}
			return item;
		}

		void attach(UUID postId, UUID ownerId, List<UUID> mediaIds) {
			if (mediaIds.size() > MAX_IMAGES) {
				throw ServiceException.badRequest("a post can have at most " + MAX_IMAGES + " images");
			}
			if (new HashSet<>(mediaIds).size() != mediaIds.size()) {
				throw ServiceException.badRequest("mediaIds must not repeat");
			}
			List<PostMedia> rows = new ArrayList<>(mediaIds.size());
			for (int i = 0; i < mediaIds.size(); i++) {
				Media item = requireOwned(mediaIds.get(i), ownerId);
				requireUnused(item.getId());
				rows.add(new PostMedia(postId, item.getId(), item.getMediaType(), (short) i));
			}
			postMedia.saveAll(rows);
		}

		void requireUnused(UUID mediaId) {
			if (postMedia.existsByMediaId(mediaId) || storyMedia.existsByMediaId(mediaId)) {
				throw new ServiceException(409, "MEDIA_ALREADY_USED", "media is already attached");
			}
		}
}
