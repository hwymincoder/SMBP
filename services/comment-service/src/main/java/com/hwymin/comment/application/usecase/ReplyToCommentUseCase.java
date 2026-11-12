package com.hwymin.comment.application.usecase;

import com.hwymin.comment.application.command.MediaItem;
import com.hwymin.comment.application.command.WriteCommentCommand;
import com.hwymin.comment.application.exception.CommentNotFoundException;
import com.hwymin.comment.application.exception.ReplyDepthExceededException;
import com.hwymin.comment.domain.entity.Comment;
import com.hwymin.comment.domain.repository.CommentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * C-02: trả lời một bình luận gốc. Chỉ một cấp; bình luận cha đã xoá, hoặc nằm trên bài viết người trả lời không xem
 * được, thì không trả lời được.
 */
@Service
public class ReplyToCommentUseCase {

	private final CommentRepository comments;
	private final CommentWriter writer;
	private final PostVisibility posts;

	ReplyToCommentUseCase(CommentRepository comments, CommentWriter writer, PostVisibility posts) {
		this.comments = comments;
		this.writer = writer;
		this.posts = posts;
	}

	@Transactional
	public CommentDetails reply(UUID parentId, WriteCommentCommand command) {
		if (parentId == null || command.authorId() == null) {
			throw new IllegalArgumentException("parentId and authorId are required");
		}
		Comment parent = comments.findById(parentId).filter(c -> !c.isDeleted())
				.orElseThrow(CommentNotFoundException::new);
		// Không xem được bài thì cũng không thấy bình luận: báo như bình luận không tồn tại.
		if (posts.visibleTo(parent.getPostId(), command.authorId()).isEmpty()) {
			throw new CommentNotFoundException();
		}
		if (parent.isReply()) {
			throw new ReplyDepthExceededException();
		}
		List<MediaItem> media = CommentInput.media(command.media());
		Comment reply = Comment.replyTo(parent, command.authorId(),
				CommentInput.content(command.content(), !media.isEmpty()),
				CommentInput.mentions(command.mentionedUserIds()));
		CommentDetails saved = writer.save(reply, media, parent.getAuthorId());
		comments.addToReplyCount(parentId, 1);
		return saved;
	}
}
