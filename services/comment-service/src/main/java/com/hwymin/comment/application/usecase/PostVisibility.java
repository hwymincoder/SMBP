package com.hwymin.comment.application.usecase;

import com.hwymin.comment.domain.port.PostLookup;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

/**
 * Bình luận của một bài viết, cả đọc lẫn ghi, chỉ dành cho người xem được bài đó (post-service quyết định: bài còn,
 * không PRIVATE, hai bên không chặn nhau, PUBLIC hoặc là bạn bè). Bài không xem được được coi như không tồn tại để
 * không lộ là nó có.
 */
@Component
class PostVisibility {

	private final PostLookup posts;

	PostVisibility(PostLookup posts) {
		this.posts = posts;
	}

	/** @return thông tin bài viết nếu viewerId xem được; rỗng nếu bài không có hoặc không được xem */
	Optional<PostLookup.PostInfo> visibleTo(UUID postId, UUID viewerId) {
		return posts.find(postId, viewerId).filter(PostLookup.PostInfo::viewable);
	}
}
