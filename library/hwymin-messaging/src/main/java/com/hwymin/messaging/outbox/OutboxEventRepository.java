package com.hwymin.messaging.outbox;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface OutboxEventRepository extends JpaRepository<OutboxEvent, UUID> {

	/**
	 * Khoá một lô event chưa publish. Phải gọi trong transaction: khoá dòng chỉ sống tới lúc commit.
	 * <p>
	 * SKIP LOCKED: nhiều instance publisher chạy song song không chờ nhau và không lấy trùng dòng, instance đến sau
	 * bỏ qua các dòng đang bị khoá thay vì bị chặn. Đánh đổi: thứ tự giữa các lô do các instance khác nhau giữ không
	 * còn được đảm bảo; cần thứ tự tuyệt đối theo khoá thì chỉ chạy một publisher.
	 */
	@Query(value = """
			SELECT * FROM outbox_event
			WHERE published_at IS NULL
			ORDER BY occurred_at, id
			LIMIT :batchSize
			FOR UPDATE SKIP LOCKED
			""", nativeQuery = true)
	List<OutboxEvent> lockNextBatch(@Param("batchSize") int batchSize);
}
