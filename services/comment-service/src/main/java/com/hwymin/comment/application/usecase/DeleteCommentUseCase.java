package com.hwymin.comment.application.usecase;

import com.hwymin.comment.application.exception.CommentNotFoundException;
import com.hwymin.comment.application.exception.NotCommentAuthorException;
import com.hwymin.comment.domain.entity.Comment;
import com.hwymin.comment.domain.event.CommentDeletedPayload;
import com.hwymin.comment.domain.repository.CommentRepository;
import com.hwymin.comment.domain.repository.PostCommentStatsRepository;
import com.hwymin.messaging.outbox.OutboxRecorder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * C-06: tác giả xoá mềm bình luận. Dòng vẫn còn để reply bên dưới không mất cha; số đếm của bài viết và reply_count
 * của bình luận cha giảm theo. Xoá lại một bình luận đã xoá là no-op (gọi lại an toàn, không trừ đếm hai lần).
 */
@Service
public class DeleteCommentUseCase {

	static final String COMMENT_DELETED = "comment.comment.deleted.v1";

	private final CommentRepository comments;
	private final PostCommentStatsRepository stats;
	private final OutboxRecorder outbox;

	public DeleteCommentUseCase(CommentRepository comments, PostCommentStatsRepository stats, OutboxRecorder outbox) {
		this.comments = comments;
		this.stats = stats;
		this.outbox = outbox;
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
		outbox.record("comment", comment.getId().toString(), COMMENT_DELETED, comment.getPostId().toString(),
				new CommentDeletedPayload(comment.getId(), comment.getPostId(), comment.getAuthorId(),
						comment.getPostAuthorId(), comment.getParentId(), comment.getDeletedAt()));
	}
}
