package com.hwymin.orchestrator.domain.port;

import java.util.UUID;

/**
 * Việc "bắt đầu một backfill feed", nhìn từ phía use case. Cố ý là interface thuần (không import framework): use case
 * không cần biết workflow chạy trên Zeebe, message BPMN tên gì hay gọi qua REST hay gRPC. Đó là chi tiết của tầng
 * infrastructure, nên thay engine hay dựng use case trong test không phải kéo theo cả Camunda client.
 */
public interface WorkflowStarter {

	/**
	 * Bắt đầu backfill cho cặp bạn bè (userId nhận post của friendId).
	 * <p>
	 * {@code requestId} là khoá chống trùng: gọi lại với cùng requestId chỉ được tính là MỘT lần bắt đầu, và lần gọi
	 * trùng không ném lỗi. Lỗi thật (không liên lạc được với workflow engine...) được ném ra để bên gọi rollback và thử
	 * lại.
	 */
	void startBackfill(UUID userId, UUID friendId, UUID requestId);
}
