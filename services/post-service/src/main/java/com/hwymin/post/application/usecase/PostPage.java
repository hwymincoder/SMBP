package com.hwymin.post.application.usecase;

import java.util.List;

public record PostPage(List<PostDetails> items, String nextCursor) {
}
