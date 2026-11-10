package com.hwymin.comment.domain.port;

import java.util.Optional;
import java.util.UUID;

public interface PostLookup {

	record PostInfo(UUID authorId, boolean viewable) {
	}

	Optional<PostInfo> find(UUID postId, UUID viewerId);
}
