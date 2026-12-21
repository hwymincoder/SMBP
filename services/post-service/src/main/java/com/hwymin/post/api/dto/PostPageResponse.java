package com.hwymin.post.api.dto;

import com.hwymin.post.application.usecase.PostPage;

import java.util.List;

public record PostPageResponse(List<PostResponse> items, String nextCursor) {

		public static PostPageResponse of(PostPage page) {
			return new PostPageResponse(page.items().stream().map(PostResponse::of).toList(), page.nextCursor());
		}
}
