package com.hwymin.messaging.inbox;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

public interface ConsumedEventRepository extends JpaRepository<ConsumedEvent, ConsumedEventId> {

	/**
	 * Trả về 1 nếu chèn được (lần đầu), 0 nếu đã có. Một câu lệnh nguyên tử thay cho "SELECT rồi INSERT": kiểu kiểm
	 * tra-rồi-ghi hở giữa hai bước, hai lần giao trùng cùng lúc đều thấy "chưa có" và đều xử lý.
	 * Với ON CONFLICT, lượt đến sau chờ transaction của lượt trước; lượt trước commit thì lượt sau nhận 0,
	 * lượt trước rollback thì lượt sau chèn được và xử lý.
	 */
	@Modifying
	@Query(value = """
			INSERT INTO consumed_event (event_id, consumer, consumed_at)
			VALUES (:eventId, :consumer, now())
			ON CONFLICT (event_id, consumer) DO NOTHING
			""", nativeQuery = true)
	int insertIfAbsent(@Param("eventId") UUID eventId, @Param("consumer") String consumer);
}
