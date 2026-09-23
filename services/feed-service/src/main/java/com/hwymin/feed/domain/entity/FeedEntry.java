package com.hwymin.feed.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import org.springframework.data.domain.Persistable;

import java.time.Instant;
import java.util.UUID;

/**
 * Một bài viết trong feed của một người dùng. post_id/author_id chỉ là UUID nhận từ event, không có FK.
 * <p>
 * Implements Persistable vì khoá được gán sẵn (không sinh): nếu không, Spring Data thấy id khác null sẽ coi là entity
 * cũ và merge, tức là chạy một SELECT thừa trước mỗi INSERT.
 */
@Entity
@Table(name = "feed_entry")
@IdClass(FeedEntryId.class)
public class FeedEntry implements Persistable<FeedEntryId> {

	@Id
	@Column(name = "user_id")
	private UUID userId;

	@Id
	@Column(name = "post_id")
	private UUID postId;

	@Column(name = "author_id", nullable = false)
	private UUID authorId;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	@Transient
	private boolean isNew = true;

	protected FeedEntry() {
	}

	public FeedEntry(UUID userId, UUID postId, UUID authorId, Instant createdAt) {
		this.userId = userId;
		this.postId = postId;
		this.authorId = authorId;
		this.createdAt = createdAt;
	}

	@Override
	public FeedEntryId getId() {
		return new FeedEntryId(userId, postId);
	}

	@Override
	public boolean isNew() {
		return isNew;
	}

	@PostPersist
	@PostLoad
	void markNotNew() {
		this.isNew = false;
	}
}
