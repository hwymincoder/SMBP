package com.hwymin.post.application.usecase;

import com.hwymin.post.domain.repository.PostRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

/**
 * Các post gần nhất của một tác giả, cho backfill feed. Chỉ đọc, nên gọi lại bao nhiêu lần cũng an toàn. Việc kiểm tra
 * limit có hợp lệ không là kiểm tra đầu vào của API nên nằm ở controller, không nằm ở đây.
 */
@Service
public class FindBackfillPostsUseCase {

	private final PostRepository posts;

	public FindBackfillPostsUseCase(PostRepository posts) {
		this.posts = posts;
	}

	/** Mới nhất trước; chỉ trả id (người gọi chỉ cần danh sách id để ghi vào feed). */
	public List<UUID> recentPostIds(UUID authorId, int limit) {
		return posts.findRecentIdsByAuthor(authorId, PageRequest.of(0, limit));
	}
}
