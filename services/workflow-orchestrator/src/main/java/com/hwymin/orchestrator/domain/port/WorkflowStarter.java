package com.hwymin.orchestrator.domain.port;

import java.util.UUID;

public interface WorkflowStarter {

	void startBackfill(UUID userId, UUID friendId, UUID friendshipId, UUID requestId);
}
