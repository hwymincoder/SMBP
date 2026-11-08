package com.hwymin.comment.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "comments")
public class Comment {

	/** Lý do xoá duy nhất hiện có: tác giả tự xoá. Cột delete_reason để dành cho kiểm duyệt sau này. */
	public static final String DELETED_BY_AUTHOR = "AUTHOR";

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	// Chỉ là UUID, không có quan hệ JPA: bài viết thuộc post-service, nằm ở postdb.
	@Column(name = "post_id", nullable = false)
	private UUID postId;

	// Tương tự: người dùng thuộc user-service, nằm ở userdb.
	@Column(name = "author_id", nullable = false)
	private UUID authorId;

	@Column(name = "post_author_id")
	private UUID postAuthorId;

	/** NULL = bình luận gốc. Giữ dạng UUID thay vì @ManyToOne để không vô tình kéo cả cây reply lên. */
	@Column(name = "parent_id")
	private UUID parentId;

	/** Có thể rỗng khi bình luận chỉ có ảnh. */
	@Column(nullable = false)
	private String content;

	@Convert(converter = UuidListJsonConverter.class)
	@JdbcTypeCode(SqlTypes.JSON)
	@Column(nullable = false, columnDefinition = "jsonb")
	private List<UUID> mentions = List.of();

	/**
	 * Số reply CHƯA bị xoá. Chỉ đổi bằng câu UPDATE nguyên tử trong CommentRepository (hai người cùng reply một lúc
	 * không làm mất lượt đếm), không qua field này.
	 */
	@Column(name = "reply_count", nullable = false)
	private int replyCount;

	@Column(name = "is_edited", nullable = false)
	private boolean edited;

	@Column(name = "edited_at")
	private Instant editedAt;

	@Column(name = "is_deleted", nullable = false)
	private boolean deleted;

	@Column(name = "delete_reason", length = 20)
	private String deleteReason;

	@Column(name = "deleted_at")
	private Instant deletedAt;

	@Column(name = "deleted_by")
	private UUID deletedBy;

	/** Hai lần sửa/xoá cùng lúc trên một bình luận: lần ghi sau thất bại thay vì âm thầm đè lần trước. */
	@Version
	@Column(nullable = false)
	private int version;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	protected Comment() {
	}

	private Comment(UUID postId, UUID postAuthorId, UUID authorId, UUID parentId, String content, List<UUID> mentions) {
		this.postId = postId;
		this.postAuthorId = postAuthorId;
		this.authorId = authorId;
		this.parentId = parentId;
		this.content = content;
		this.mentions = List.copyOf(mentions);
		this.createdAt = now();
		this.updatedAt = this.createdAt;
	}

	public static Comment root(UUID postId, UUID postAuthorId, UUID authorId, String content, List<UUID> mentions) {
		return new Comment(postId, postAuthorId, authorId, null, content, mentions);
	}

	/** Reply nằm cùng bài viết với bình luận cha. Chỉ một cấp: bên gọi phải chặn reply vào một reply. */
	public static Comment replyTo(Comment parent, UUID authorId, String content, List<UUID> mentions) {
		if (parent.isReply()) {
			throw new IllegalArgumentException("a reply cannot have replies");
		}
		return new Comment(parent.postId, parent.postAuthorId, authorId, parent.id, content, mentions);
	}

	public boolean isReply() {
		return parentId != null;
	}

	public boolean isAuthor(UUID userId) {
		return authorId.equals(userId);
	}

	public void edit(String newContent, List<UUID> newMentions) {
		this.content = newContent;
		this.mentions = List.copyOf(newMentions);
		this.edited = true;
		this.editedAt = now();
		this.updatedAt = this.editedAt;
	}

	/** Xoá mềm: giữ dòng để các reply bên dưới vẫn còn bình luận cha. */
	public void softDelete(UUID by, String reason) {
		this.deleted = true;
		this.deleteReason = reason;
		this.deletedBy = by;
		this.deletedAt = now();
		this.updatedAt = this.deletedAt;
	}

	// Postgres chỉ lưu tới micro giây. Cắt sẵn ở đây để giá trị trả về ngay sau khi tạo trùng với giá trị đọc lại từ DB
	// (cursor phân trang được tạo từ chính giá trị này).
	private static Instant now() {
		return Instant.now().truncatedTo(ChronoUnit.MICROS);
	}

	public UUID getId() {
		return id;
	}

	public UUID getPostId() {
		return postId;
	}

	public UUID getPostAuthorId() {
		return postAuthorId;
	}

	public UUID getAuthorId() {
		return authorId;
	}

	public UUID getParentId() {
		return parentId;
	}

	public String getContent() {
		return content;
	}

	public List<UUID> getMentions() {
		return mentions;
	}

	public int getReplyCount() {
		return replyCount;
	}

	public boolean isEdited() {
		return edited;
	}

	public Instant getEditedAt() {
		return editedAt;
	}

	public boolean isDeleted() {
		return deleted;
	}

	public String getDeleteReason() {
		return deleteReason;
	}

	public Instant getDeletedAt() {
		return deletedAt;
	}

	public UUID getDeletedBy() {
		return deletedBy;
	}

	public int getVersion() {
		return version;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public Instant getUpdatedAt() {
		return updatedAt;
	}
}
