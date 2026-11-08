package com.hwymin.feed.domain.port;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface PostCatalog {

	record Media(UUID mediaId, String url, String mediaType) {
	}

	record Post(UUID postId, UUID authorId, String content, String visibility, List<Media> media, Instant createdAt) {
	}

	List<Post> batch(Collection<UUID> postIds);
}
