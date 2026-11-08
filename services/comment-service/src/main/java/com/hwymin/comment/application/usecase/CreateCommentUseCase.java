package com.hwymin.comment.application.usecase;

import com.hwymin.comment.application.command.MediaItem;
import com.hwymin.comment.application.command.WriteCommentCommand;
import com.hwymin.comment.application.exception.PostNotFoundException;
import com.hwymin.comment.domain.entity.Comment;
import com.hwymin.comment.domain.port.PostLookup;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/** C-01: bình luận gốc vào bài viết, có thể kèm ảnh và @mention. */
@Service
public class CreateCommentUseCase {

	private final CommentWriter writer;
	private final PostLookup posts;

	public CreateCommentUseCase(CommentWriter writer, PostLookup posts) {
		this.writer = writer;
		this.posts = posts;
	}

	@Transactional
	public CommentDetails create(UUID postId, WriteCommentCommand command) {
		if (postId == null || command.authorId() == null) {
			throw new IllegalArgumentException("postId and authorId are required");
		}
		PostLookup.PostInfo post = posts.find(postId, command.authorId()).filter(PostLookup.PostInfo::viewable)
				.orElseThrow(PostNotFoundException::new);
		List<MediaItem> media = CommentInput.media(command.media());
		Comment comment = Comment.root(postId, post.authorId(), command.authorId(),
				CommentInput.content(command.content(), !media.isEmpty()),
				CommentInput.mentions(command.mentionedUserIds()));
		return writer.save(comment, media, null);
	}
}
