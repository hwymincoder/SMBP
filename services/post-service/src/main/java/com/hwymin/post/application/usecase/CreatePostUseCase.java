package com.hwymin.post.application.usecase;

import com.hwymin.messaging.outbox.OutboxRecorder;
import com.hwymin.post.domain.entity.Post;
import com.hwymin.post.domain.event.PostCreatedPayload;
import com.hwymin.post.domain.repository.PostRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class CreatePostUseCase {

	/** Tên event = tên topic. Đổi payload theo cách phá vỡ consumer thì tạo .v2, đừng sửa .v1. */
	static final String POST_CREATED = "post.post.created.v1";

	private final PostRepository posts;
	private final OutboxRecorder outbox;

	public CreatePostUseCase(PostRepository posts, OutboxRecorder outbox) {
		this.posts = posts;
		this.outbox = outbox;
	}

	// Ghi bài viết và dòng outbox trong CÙNG một transaction: cả hai cùng commit hoặc cùng rollback.
	// Không gọi Kafka ở đây; việc gửi là của OutboxPublisher, chạy sau khi transaction này đã commit.
	@Transactional
	public UUID create(UUID authorId, String content) {
		Post post = posts.save(new Post(authorId, content));
		outbox.record("post", post.getId().toString(), POST_CREATED,
				authorId.toString(),
				new PostCreatedPayload(post.getId(), authorId, content, post.getCreatedAt()));
		return post.getId();
	}
}
