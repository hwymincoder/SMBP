package com.hwymin.comment.application.usecase;

import com.hwymin.comment.application.command.MediaItem;
import com.hwymin.comment.application.command.WriteCommentCommand;
import com.hwymin.comment.domain.entity.Comment;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/** C-01: bình luận gốc vào bài viết, có thể kèm ảnh và @mention. */
@Service
public class CreateCommentUseCase {

	private final CommentWriter writer;

	public CreateCommentUseCase(CommentWriter writer) {
		this.writer = writer;
	}

	// TODO(Bài 7): chưa kiểm tra bài viết postId có tồn tại không. Hướng đã chọn trong sơ đồ: nghe event post.* từ Kafka.
	@Transactional
	public CommentDetails create(UUID postId, WriteCommentCommand command) {
		if (postId == null || command.authorId() == null) {
			throw new IllegalArgumentException("postId and authorId are required");
		}
		List<MediaItem> media = CommentInput.media(command.media());
		Comment comment = Comment.root(postId, command.authorId(), CommentInput.content(command.content(), !media.isEmpty()),
				CommentInput.mentions(command.mentionedUserIds()));
		return writer.save(comment, media, null);
	}
}
