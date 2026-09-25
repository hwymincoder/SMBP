package com.hwymin.post.api.controller;

import com.hwymin.post.api.dto.BackfillResponse;
import com.hwymin.post.application.usecase.FindBackfillPostsUseCase;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

/** API nội bộ giữa các service (không phải API cho client). Chỉ đọc, nên gọi lại bao nhiêu lần cũng an toàn. */
@RestController
@RequestMapping("/internal/posts")
class InternalPostController {

	static final int MAX_LIMIT = 100;

	private final FindBackfillPostsUseCase findBackfillPosts;

	InternalPostController(FindBackfillPostsUseCase findBackfillPosts) {
		this.findBackfillPosts = findBackfillPosts;
	}

	@GetMapping("/backfill")
	BackfillResponse backfill(@RequestParam UUID authorId, @RequestParam(defaultValue = "20") int limit) {
		// 400 chứ không phải 5xx: đây là lỗi của người gọi, thử lại y nguyên thì vẫn lỗi. Bên gọi (worker) dựa vào
		// phân biệt này để không retry vô ích. authorId sai định dạng cũng ra 400 (Spring tự trả).
		if (limit < 1 || limit > MAX_LIMIT) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "limit must be between 1 and " + MAX_LIMIT);
		}
		return new BackfillResponse(findBackfillPosts.recentPostIds(authorId, limit));
	}
}
