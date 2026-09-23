package com.hwymin.orchestrator.application.usecase;

import com.hwymin.orchestrator.domain.port.WorkflowStarter;
import com.hwymin.messaging.inbox.InboxGuard;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/** Biến một FriendshipCreated thành một lần chạy workflow friend-backfill, đúng một lần cho mỗi event. */
@Service
public class StartBackfillUseCase {

	/** Tên handler, cùng eventId làm PK của consumed_event. */
	static final String CONSUMER = "friend-backfill.start-workflow";

	private final InboxGuard inbox;
	private final WorkflowStarter workflows;
	private final Counter startAttempts;

	StartBackfillUseCase(InboxGuard inbox, WorkflowStarter workflows, MeterRegistry metrics) {
		this.inbox = inbox;
		this.workflows = workflows;
		// Đếm số lần THẬT SỰ gọi workflow engine (sau InboxGuard). Nếu guard hỏng thì con số này lệch khỏi số event.
		this.startAttempts = Counter.builder("backfill.workflow.start.attempts").register(metrics);
	}

	// Gọi workflow engine TRONG transaction, sau InboxGuard. Engine lỗi thì ném ra, transaction rollback (consumed_event
	// không được ghi), Kafka giao lại event. Ngược lại, nếu engine đã nhận mà commit lỗi thì lần giao lại sẽ gọi lần hai:
	// hai hệ thống không có transaction chung. eventId được đưa cho WorkflowStarter làm khoá chống trùng để chặn đúng
	// khe hở đó ở phía engine.
	@Transactional
	public void onFriendshipCreated(UUID eventId, UUID userId, UUID friendId) {
		if (!inbox.firstTime(eventId, CONSUMER)) {
			return;
		}
		startAttempts.increment();
		workflows.startBackfill(userId, friendId, eventId);
	}
}
