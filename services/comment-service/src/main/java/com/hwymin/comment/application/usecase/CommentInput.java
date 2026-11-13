package com.hwymin.comment.application.usecase;

import com.hwymin.comment.application.command.MediaItem;
import com.hwymin.comment.application.exception.InvalidCommentException;

import java.net.URI;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

/** Luật nội dung dùng chung cho tạo, trả lời và sửa bình luận: chuẩn hoá đầu vào hoặc ném InvalidCommentException. */
final class CommentInput {

	static final int MAX_CONTENT_LENGTH = 2000;
	static final int MAX_MENTIONS = 20;
	static final int MAX_MEDIA = 4;
	static final int MAX_URL_LENGTH = 1000;
	/** Chỉ hỗ trợ ảnh (spec C-01). */
	static final String IMAGE = "IMAGE";

	private CommentInput() {
	}

	/** Bình luận chỉ có ảnh thì nội dung được rỗng; không có ảnh thì bắt buộc có chữ. */
	static String content(String raw, boolean hasMedia) {
		String content = raw == null ? "" : raw.strip();
		if (content.isEmpty() && !hasMedia) {
			throw new InvalidCommentException("content or an image is required");
		}
		if (content.length() > MAX_CONTENT_LENGTH) {
			throw new InvalidCommentException("content must be at most " + MAX_CONTENT_LENGTH + " characters");
		}
		return content;
	}

	/** Bỏ trùng, giữ thứ tự người dùng đã nhắc. */
	static List<UUID> mentions(List<UUID> raw) {
		if (raw == null) {
			return List.of();
		}
		if (raw.stream().anyMatch(Objects::isNull)) {
			throw new InvalidCommentException("mentionedUserIds must not contain null");
		}
		List<UUID> unique = List.copyOf(new LinkedHashSet<>(raw));
		if (unique.size() > MAX_MENTIONS) {
			throw new InvalidCommentException("at most " + MAX_MENTIONS + " users can be mentioned");
		}
		return unique;
	}

	static List<MediaItem> media(List<MediaItem> raw) {
		if (raw == null) {
			return List.of();
		}
		if (raw.size() > MAX_MEDIA) {
			throw new InvalidCommentException("at most " + MAX_MEDIA + " images per comment");
		}
		List<MediaItem> media = new ArrayList<>(raw.size());
		for (MediaItem item : raw) {
			if (item == null || item.mediaId() == null) {
				throw new InvalidCommentException("media.mediaId is required");
			}
			if (item.url() == null || item.url().length() > MAX_URL_LENGTH || !isImageUrl(item.url())) {
				throw new InvalidCommentException("media.url must be an http(s) URL or a same-site path (/...) of at most "
						+ MAX_URL_LENGTH + " characters");
			}
			String type = item.mediaType() == null ? IMAGE : item.mediaType().toUpperCase(Locale.ROOT);
			if (!IMAGE.equals(type)) {
				throw new InvalidCommentException("media.mediaType must be " + IMAGE);
			}
			if (!positiveOrNull(item.width()) || !positiveOrNull(item.height())) {
				throw new InvalidCommentException("media.width and media.height must be positive");
			}
			media.add(new MediaItem(item.mediaId(), item.url(), type, item.width(), item.height()));
		}
		return List.copyOf(media);
	}

	private static boolean positiveOrNull(Integer value) {
		return value == null || value > 0;
	}

	/**
	 * URL ảnh do post-service trả về khi upload. Có hai dạng tuỳ MINIO_PUBLIC_URL:
	 * tuyệt đối http(s)://host/... (chạy local: http://localhost:9000) hoặc đường dẫn trên cùng trang /... (EC2: /media,
	 * nginx chuyển /media sang MinIO). Chặn "//host-khác" (trình duyệt hiểu là trang khác), javascript:, data: và
	 * ký tự không hợp lệ trong URI như dấu cách hay "\".
	 */
	private static boolean isImageUrl(String url) {
		try {
			URI uri = new URI(url);
			if (uri.getScheme() == null) {
				return url.startsWith("/") && !url.startsWith("//");
			}
			return ("http".equalsIgnoreCase(uri.getScheme()) || "https".equalsIgnoreCase(uri.getScheme()))
					&& uri.getHost() != null;
		}
		catch (Exception ex) {
			return false;
		}
	}
}
