package com.hwymin.messaging.inbox;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

public interface ConsumedEventRepository extends JpaRepository<ConsumedEvent, ConsumedEventId> {

	@Modifying
	@Query(value = """
			INSERT INTO consumed_event (event_id, consumer, consumed_at)
			VALUES (:eventId, :consumer, now())
			ON CONFLICT (event_id, consumer) DO NOTHING
			""", nativeQuery = true)
	int insertIfAbsent(@Param("eventId") UUID eventId, @Param("consumer") String consumer);
}
