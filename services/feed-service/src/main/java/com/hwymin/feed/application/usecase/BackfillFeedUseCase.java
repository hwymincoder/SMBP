package com.hwymin.feed.application.usecase;

import com.hwymin.feed.application.command.BulkInsertFeedCommand;
import com.hwymin.feed.domain.repository.FeedBackfillRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Các bước backfill feed do workflow (Zeebe) điều khiển. Use case này KHÔNG giữ trạng thái của workflow: không có bảng
 * "đang chạy đến đâu". Mỗi bước là một thao tác nhỏ, gọi lại an toàn, và là ranh giới transaction của nó.
 */
@Service
public class BackfillFeedUseCase {

	/** Quy tắc nghiệp vụ từ chối: người dùng bị khoá nên không nhận backfill. Api dịch nó thành 409. */
	public static class UserBlockedException extends RuntimeException {

		public UserBlockedException(UUID userId) {
			super("user " + userId + " is blocked");
		}
	}

	private final FeedBackfillRepository backfill;

	public BackfillFeedUseCase(FeedBackfillRepository backfill) {
		this.backfill = backfill;
	}

	@Transactional
	public FeedBackfillRepository.InsertResult bulkInsert(BulkInsertFeedCommand command) {
		return backfill.bulkInsert(command.userId(), command.authorId(), command.postIds(), command.workflowKey());
	}

	/** Kiểm tra nghiệp vụ SAU khi đã chèn: ném {@link UserBlockedException} nếu người dùng bị khoá. */
	@Transactional(readOnly = true)
	public void confirm(UUID userId) {
		if (backfill.isBlocked(userId)) {
			throw new UserBlockedException(userId);
		}
	}

	@Transactional
	public int deleteCreatedBy(long workflowKey) {
		return backfill.deleteCreatedBy(workflowKey);
	}
}
