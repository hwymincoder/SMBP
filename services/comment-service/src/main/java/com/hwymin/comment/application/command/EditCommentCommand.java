package com.hwymin.comment.application.command;

import java.util.List;
import java.util.UUID;

/** Sửa nội dung và danh sách mention; ảnh đính kèm không sửa được. editorId lấy từ access token. */
public record EditCommentCommand(UUID commentId, UUID editorId, String content, List<UUID> mentionedUserIds) {
}
