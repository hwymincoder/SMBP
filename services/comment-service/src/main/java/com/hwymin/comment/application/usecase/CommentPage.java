package com.hwymin.comment.application.usecase;

import java.util.List;

/** Một trang bình luận, cũ trước mới sau. nextCursor NULL nghĩa là đã hết. */
public record CommentPage(List<CommentDetails> items, String nextCursor) {
}
