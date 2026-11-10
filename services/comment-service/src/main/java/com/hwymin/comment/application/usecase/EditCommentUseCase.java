package com.hwymin.comment.application.usecase;

import com.hwymin.comment.application.command.EditCommentCommand;
import com.hwymin.comment.application.exception.CommentNotFoundException;
import com.hwymin.comment.application.exception.NotCommentAuthorException;
import com.hwymin.comment.domain.entity.Comment;
import com.hwymin.comment.domain.repository.CommentMediaRepository;
import com.hwymin.comment.domain.repository.CommentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** C-05: tác giả sửa nội dung và mention. Hai lần sửa đồng thời: lần sau thất bại nhờ @Version (api trả 409). */
@Service
public class EditCommentUseCase {

	private final CommentRepository comments;
	private final CommentMediaRepository media;
	private final CommentAssembler assembler;

	public EditCommentUseCase(CommentRepository comments, CommentMediaRepository media, CommentAssembler assembler) {
		this.comments = comments;
		this.media = media;
		this.assembler = assembler;
	}

	@Transactional
	public CommentDetails edit(EditCommentCommand command) {
		Comment comment = comments.findById(command.commentId()).filter(c -> !c.isDeleted())
				.orElseThrow(CommentNotFoundException::new);
		if (!comment.isAuthor(command.editorId())) {
			throw new NotCommentAuthorException();
		}
		// Ảnh không sửa được, nên bình luận có ảnh vẫn được phép xoá hết chữ.
		String content = CommentInput.content(command.content(), media.existsByCommentId(comment.getId()));
		comment.edit(content, CommentInput.mentions(command.mentionedUserIds()));
		// Flush ngay để xung đột @Version lộ ra trong transaction này, trước khi trả kết quả.
		comments.flush();
		return assembler.withMedia(comment);
	}
}
