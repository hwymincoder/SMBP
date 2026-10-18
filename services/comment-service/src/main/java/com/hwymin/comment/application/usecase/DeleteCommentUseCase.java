package com.hwymin.comment.application.usecase;

import com.hwymin.comment.application.exception.CommentNotFoundException;
import com.hwymin.comment.application.exception.NotCommentAuthorException;
import com.hwymin.comment.domain.entity.Comment;
import com.hwymin.comment.domain.repository.CommentRepository;
import com.hwymin.comment.domain.repository.PostCommentStatsRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * C-06: tác giả xoá mềm bình luận. Dòng vẫn còn để reply bên dưới không mất cha; số đếm của bài viết và reply_count
 * của bình luận cha giảm theo. Xoá lại một bình luận đã xoá là no-op (gọi lại an toàn, không trừ đếm hai lần).
 */
@Service
public class DeleteCommentUseCase {

	private final CommentRepository comments;
	private final PostCommentStatsRepository stats;

	public DeleteCommentUseCase(CommentRepository comments, PostCommentStatsRepository stats) {
		this.comments = comments;
		this.stats = stats;
	}

	@Transactional
	public void delete(UUID commentId, UUID userId) {
		Comment comment = comments.findById(commentId).orElseThrow(CommentNotFoundException::new);
		if (!comment.isAuthor(userId)) {
			throw new NotCommentAuthorException();
		}
		if (comment.isDeleted()) {
			return;
		}
		comment.softDelete(userId, Comment.DELETED_BY_AUTHOR);
		// Flush trước khi trừ đếm: hai lần xoá đồng thời thì lần sau vướng @Version ở đây và rollback cả phần trừ đếm.
		comments.flush();
		stats.decrement(comment.getPostId());
		if (comment.isReply()) {
			comments.addToReplyCount(comment.getParentId(), -1);
		}
	}
}
