package com.hwymin.comment.api.dto;

import java.util.List;
import java.util.UUID;

/** PUT thay toàn bộ phần sửa được: mentionedUserIds bỏ trống nghĩa là không còn mention nào. */
public record UpdateCommentRequest(String content, List<UUID> mentionedUserIds) {
}
