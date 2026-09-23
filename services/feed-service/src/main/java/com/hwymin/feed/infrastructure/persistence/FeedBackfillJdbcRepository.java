package com.hwymin.feed.infrastructure.persistence;

import com.hwymin.feed.domain.repository.FeedBackfillRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * Các thao tác backfill feed do workflow (Zeebe) điều khiển. Service này KHÔNG giữ trạng thái của workflow: không có
 * bảng "đang chạy đến đâu". Nó chỉ cung cấp các thao tác nhỏ, gọi lại an toàn, và đánh dấu dòng nào do workflow nào tạo.
 */
@Component
public class FeedBackfillJdbcRepository implements FeedBackfillRepository {

	private final JdbcTemplate jdbc;

	public FeedBackfillJdbcRepository(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}

	// Không có @Transactional ở đây: ranh giới transaction là của use case (BackfillFeedUseCase); JdbcTemplate tự tham gia
	// transaction đang mở.
	@Override
	public InsertResult bulkInsert(UUID userId, UUID authorId, List<UUID> postIds, long workflowKey) {
		int inserted = 0;
		for (UUID postId : postIds) {
			// VA CHẠM KHOÁ CHÍNH: feed_entry có PK (user_id, post_id), và fan-out bình thường (feed.fan-out.post-created)
			// CÓ THỂ đã ghi đúng cặp này rồi. ON CONFLICT DO NOTHING giữ nguyên dòng cũ, kể cả created_by_workflow_key
			// = NULL của nó, và câu lệnh trả về 0 dòng bị ảnh hưởng (tính vào "skipped").
			//
			// Hệ quả là chủ ý và là bài học: created_by_workflow_key chỉ đánh dấu những dòng workflow này THẬT SỰ tạo
			// ra. Dòng đã có từ fan-out không mang key của ta nên compensation (deleteCreatedBy) không bao giờ đụng tới.
			// Tuyệt đối không "giải quyết" va chạm bằng DO UPDATE (sẽ nhận dòng của fan-out về cho workflow này, rồi
			// compensation xoá mất dữ liệu thật) hay bằng xoá-trước-khi-chèn.
			inserted += jdbc.update("""
					INSERT INTO feed_entry (user_id, post_id, author_id, created_at, created_by_workflow_key)
					VALUES (?, ?, ?, now(), ?)
					ON CONFLICT (user_id, post_id) DO NOTHING
					""", userId, postId, authorId, workflowKey);
		}
		return new InsertResult(inserted, postIds.size() - inserted);
	}

	@Override
	public boolean isBlocked(UUID userId) {
		return Boolean.TRUE.equals(jdbc.queryForObject(
				"SELECT EXISTS (SELECT 1 FROM blocked_user WHERE user_id = ?)", Boolean.class, userId));
	}

	/**
	 * Hoàn tác đúng phần workflow này đã tạo: chỉ xoá dòng mang created_by_workflow_key của nó.
	 * <p>
	 * Điều kiện này chính là ranh giới an toàn. Dòng do fan-out (key NULL), dòng do workflow khác, và dòng mà
	 * bulkInsert đã bỏ qua vì va chạm khoá chính (vẫn là key NULL của fan-out) đều KHÔNG khớp nên còn nguyên. Xoá theo
	 * user_id hay post_id thay cho key sẽ xoá cả dữ liệu thật của người dùng, thứ mà workflow này chưa từng tạo.
	 * Gọi lại nhiều lần cho cùng key cho cùng kết quả (idempotent), nên an toàn khi Zeebe retry compensation.
	 */
	@Override
	public int deleteCreatedBy(long workflowKey) {
		return jdbc.update("DELETE FROM feed_entry WHERE created_by_workflow_key = ?", workflowKey);
	}
}
