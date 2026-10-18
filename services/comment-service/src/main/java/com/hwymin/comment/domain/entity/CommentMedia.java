package com.hwymin.comment.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

/** Ảnh đính kèm bình luận. File đã được upload ở nơi khác; ở đây chỉ lưu tham chiếu (media_id, url) để hiển thị. */
@Entity
@Table(name = "comment_media")
public class CommentMedia {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@Column(name = "comment_id", nullable = false)
	private UUID commentId;

	@Column(name = "media_id", nullable = false)
	private UUID mediaId;

	@Column(nullable = false, length = 1000)
	private String url;

	@Column(name = "media_type", nullable = false, length = 20)
	private String mediaType;

	private Integer width;

	private Integer height;

	@Column(name = "sort_order", nullable = false)
	private short sortOrder;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	protected CommentMedia() {
	}

	public CommentMedia(UUID commentId, UUID mediaId, String url, String mediaType, Integer width, Integer height,
			short sortOrder) {
		this.commentId = commentId;
		this.mediaId = mediaId;
		this.url = url;
		this.mediaType = mediaType;
		this.width = width;
		this.height = height;
		this.sortOrder = sortOrder;
		this.createdAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
	}

	public UUID getId() {
		return id;
	}

	public UUID getCommentId() {
		return commentId;
	}

	public UUID getMediaId() {
		return mediaId;
	}

	public String getUrl() {
		return url;
	}

	public String getMediaType() {
		return mediaType;
	}

	public Integer getWidth() {
		return width;
	}

	public Integer getHeight() {
		return height;
	}

	public short getSortOrder() {
		return sortOrder;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}
}
