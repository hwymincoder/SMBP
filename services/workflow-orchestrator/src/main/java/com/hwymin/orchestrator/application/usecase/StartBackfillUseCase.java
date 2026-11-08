package com.hwymin.orchestrator.application.usecase;

import com.hwymin.messaging.inbox.InboxGuard;
import com.hwymin.orchestrator.domain.port.WorkflowStarter;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class StartBackfillUseCase {

	static final String CONSUMER = "friend-backfill.start-workflow";

	private final InboxGuard inbox;
	private final WorkflowStarter workflows;
	private final Counter startAttempts;

	StartBackfillUseCase(InboxGuard inbox, WorkflowStarter workflows, MeterRegistry metrics) {
		this.inbox = inbox;
		this.workflows = workflows;
		this.startAttempts = Counter.builder("backfill.workflow.start.attempts").register(metrics);
	}

	@Transactional
	public void onFriendshipCreated(UUID eventId, UUID userId, UUID friendId, UUID friendshipId) {
		if (!inbox.firstTime(eventId, CONSUMER)) {
			return;
		}
		startAttempts.increment();
		workflows.startBackfill(userId, friendId, friendshipId, eventId);
	}
}
