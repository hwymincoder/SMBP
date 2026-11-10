package com.hwymin.feed.infrastructure.persistence;

import com.hwymin.feed.domain.repository.BackfillJobStore;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
class BackfillJobJdbcStore implements BackfillJobStore {

	private final JdbcTemplate jdbc;

	BackfillJobJdbcStore(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}

	@Override
	public UUID start(UUID friendshipId, UUID userAId, UUID userBId, UUID triggerEventId, long workflowKey) {
		return jdbc.queryForObject("""
				INSERT INTO feed_backfill_job (id, friendship_id, user_a_id, user_b_id, trigger_event_id, workflow_key,
				    status, started_at)
				VALUES (?, ?, ?, ?, ?, ?, 'RUNNING', now())
				ON CONFLICT (trigger_event_id) DO UPDATE SET workflow_key = EXCLUDED.workflow_key
				RETURNING id""", UUID.class, UUID.randomUUID(), friendshipId, userAId, userBId, triggerEventId, workflowKey);
	}

	@Override
	public void complete(long workflowKey) {
		jdbc.update("UPDATE feed_backfill_job SET status = 'COMPLETED', completed_at = now() WHERE workflow_key = ?",
				workflowKey);
	}

	@Override
	public Optional<UUID> findByWorkflowKey(long workflowKey) {
		return jdbc.queryForList("SELECT id FROM feed_backfill_job WHERE workflow_key = ?", UUID.class, workflowKey)
				.stream().findFirst();
	}

	@Override
	public void markCompensated(UUID jobId) {
		jdbc.update("UPDATE feed_backfill_job SET status = 'COMPENSATED', completed_at = now() WHERE id = ?", jobId);
	}

	@Override
	public boolean isBlockedBetween(UUID a, UUID b) {
		return Boolean.TRUE.equals(jdbc.queryForObject("""
				SELECT EXISTS (SELECT 1 FROM blocked_pair
				               WHERE (blocker_id = ? AND blocked_id = ?) OR (blocker_id = ? AND blocked_id = ?))""",
				Boolean.class, a, b, b, a));
	}

	@Override
	public void addBlock(UUID blockerId, UUID blockedId) {
		jdbc.update("INSERT INTO blocked_pair (blocker_id, blocked_id) VALUES (?, ?) ON CONFLICT DO NOTHING", blockerId,
				blockedId);
	}

	@Override
	public void removeBlock(UUID blockerId, UUID blockedId) {
		jdbc.update("DELETE FROM blocked_pair WHERE blocker_id = ? AND blocked_id = ?", blockerId, blockedId);
	}
}
