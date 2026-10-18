package com.hwymin.comment.application.usecase;

import com.hwymin.comment.domain.entity.Comment;
import com.hwymin.comment.domain.entity.CommentMedia;

import java.util.List;

/** Một bình luận kèm ảnh của nó (theo sort_order). */
public record CommentDetails(Comment comment, List<CommentMedia> media) {
}
