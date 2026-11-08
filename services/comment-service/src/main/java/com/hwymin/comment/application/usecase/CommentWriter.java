package com.hwymin.comment.application.usecase;

import com.hwymin.comment.application.command.MediaItem;
import com.hwymin.comment.domain.entity.Comment;
import com.hwymin.comment.domain.entity.CommentMedia;
import com.hwymin.comment.domain.event.CommentCreatedPayload;
import com.hwymin.comment.domain.repository.CommentMediaRepository;
import com.hwymin.comment.domain.repository.CommentRepository;
import com.hwymin.comment.domain.repository.PostCommentStatsRepository;
import com.hwymin.messaging.outbox.OutboxRecorder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Phần ghi chung của C-01 và C-02: bình luận, ảnh, số đếm của bài viết và dòng outbox, trong transaction của bên gọi. */
@Component
class CommentWriter {

	/** Tên event = tên topic. Đổi payload theo cách phá vỡ consumer thì tạo .v2, đừng sửa .v1. */
	static final String COMMENT_CREATED = "comment.comment.created.v1";

	private final CommentRepository comments;
	private final CommentMediaRepository media;
	private final PostCommentStatsRepository stats;
	private final OutboxRecorder outbox;

	CommentWriter(CommentRepository comments, CommentMediaRepository media, PostCommentStatsRepository stats,
			OutboxRecorder outbox) {
		this.comments = comments;
		this.media = media;
		this.stats = stats;
		this.outbox = outbox;
	}

	/** @param parentAuthorId tác giả bình luận cha khi đây là reply, để notification báo cho họ; NULL nếu là bình luận gốc */
	@Transactional(propagation = Propagation.MANDATORY)
	CommentDetails save(Comment comment, List<MediaItem> items, UUID parentAuthorId) {
		Comment saved = comments.save(comment);
		List<CommentMedia> rows = new ArrayList<>(items.size());
		for (int i = 0; i < items.size(); i++) {
			MediaItem item = items.get(i);
			rows.add(new CommentMedia(saved.getId(), item.mediaId(), item.url(), item.mediaType(), item.width(),
					item.height(), (short) i));
		}
		media.saveAll(rows);
		stats.increment(saved.getPostId());
		// Khoá partition = post_id: mọi event bình luận của một bài viết đi theo đúng thứ tự.
		outbox.record("comment", saved.getId().toString(), COMMENT_CREATED, saved.getPostId().toString(),
				new CommentCreatedPayload(saved.getId(), saved.getPostId(), saved.getAuthorId(), saved.getPostAuthorId(),
						saved.getParentId(), parentAuthorId, saved.getMentions(), saved.getCreatedAt()));
		return new CommentDetails(saved, List.copyOf(rows));
	}
}
