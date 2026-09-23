package com.hwymin.feed.domain.repository;

import java.util.List;
import java.util.UUID;

/**
 * Các thao tác backfill feed do workflow điều khiển, nhìn từ phía nghiệp vụ. Cố ý là interface thuần (không import
 * framework): cách ghi xuống DB (SQL thô, ON CONFLICT...) là chi tiết của tầng infrastructure, và use case chỉ cần biết
 * các thao tác này có tác dụng gì. Mọi thao tác đều gọi lại an toàn (idempotent) vì Zeebe có thể giao lại job.
 */
public interface FeedBackfillRepository {

	record InsertResult(int inserted, int skipped) {
	}

	/** Chèn các dòng feed do workflow {@code workflowKey} tạo. Dòng đã tồn tại thì giữ nguyên và tính vào skipped. */
	InsertResult bulkInsert(UUID userId, UUID authorId, List<UUID> postIds, long workflowKey);

	boolean isBlocked(UUID userId);

	/** Xoá đúng những dòng mang {@code workflowKey}, trả về số dòng đã xoá. */
	int deleteCreatedBy(long workflowKey);
}
