package com.hwymin.feed.domain.repository;

import java.util.Optional;
import java.util.UUID;

public interface BackfillJobStore {

	UUID start(UUID friendshipId, UUID userAId, UUID userBId, UUID triggerEventId, long workflowKey);

	void complete(long workflowKey);

	Optional<UUID> findByWorkflowKey(long workflowKey);

	void markCompensated(UUID jobId);

	boolean isBlockedBetween(UUID a, UUID b);

	void addBlock(UUID blockerId, UUID blockedId);

	void removeBlock(UUID blockerId, UUID blockedId);
}
