package com.hwymin.comment.api.dto;

/** Thân response lỗi, cùng dạng với user-service: code để client rẽ nhánh, message để đọc. */
public record Problem(String code, String message) {
}
