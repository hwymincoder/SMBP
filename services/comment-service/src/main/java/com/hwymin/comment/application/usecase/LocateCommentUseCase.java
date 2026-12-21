package com.hwymin.comment.application.usecase;

import com.hwymin.comment.application.exception.CommentNotFoundException;
import com.hwymin.comment.domain.entity.Comment;
import com.hwymin.comment.domain.repository.CommentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * C-08: bài viết chứa một bình luận, để mở thông báo thì nhảy tới đúng bài. Bình luận đã xoá, hoặc nằm trên bài viết
 * người gọi không xem được, thì coi như không tồn tại.
 */
@Service
public class LocateCommentUseCase {

	private final CommentRepository comments;
	private final PostVisibility posts;

	LocateCommentUseCase(CommentRepository comments, PostVisibility posts) {
		this.comments = comments;
		this.posts = posts;
	}

	@Transactional(readOnly = true)
	public UUID postOf(UUID commentId, UUID viewerId) {
		Comment comment = comments.findById(commentId).filter(c -> !c.isDeleted())
				.orElseThrow(CommentNotFoundException::new);
		if (posts.visibleTo(comment.getPostId(), viewerId).isEmpty()) {
			throw new CommentNotFoundException();
		}
		return comment.getPostId();
	}
}
