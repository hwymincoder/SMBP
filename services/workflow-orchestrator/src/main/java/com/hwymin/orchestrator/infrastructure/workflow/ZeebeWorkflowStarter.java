package com.hwymin.orchestrator.infrastructure.workflow;

import com.hwymin.orchestrator.domain.port.WorkflowStarter;
import io.camunda.client.CamundaClient;
import io.camunda.client.api.command.ClientException;
import io.camunda.client.api.command.ClientHttpException;
import io.camunda.client.api.command.ClientStatusException;
import io.grpc.Status;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;

/** Bắt đầu process instance friend-backfill trên Zeebe bằng cách publish message start event. */
@Component
public class ZeebeWorkflowStarter implements WorkflowStarter {

	private static final Logger log = LoggerFactory.getLogger(ZeebeWorkflowStarter.class);

	/** Tên message của message start event trong friend-backfill.bpmn. */
	static final String START_MESSAGE = "friendship-created";

	private final CamundaClient zeebe;

	ZeebeWorkflowStarter(CamundaClient zeebe) {
		this.zeebe = zeebe;
	}

	// Được gọi TRONG transaction của use case, sau InboxGuard. Zeebe lỗi thì ném ra, transaction rollback
	// (consumed_event không được ghi), Kafka giao lại event. Ngược lại, nếu Zeebe đã nhận mà commit lỗi thì lần giao lại
	// sẽ publish lần hai: hai hệ thống không có transaction chung. messageId bên dưới chặn đúng khe hở đó ở phía Zeebe.
	@Override
	public void startBackfill(UUID userId, UUID friendId, UUID requestId) {
		String correlationId = requestId.toString();
		try {
			zeebe.newPublishMessageCommand()
					.messageName(START_MESSAGE)
					.correlationKey(correlationId)
					// messageId + TTL > 0: Zeebe từ chối message cùng (tên, correlationKey, messageId) đang còn hạn. TTL = 0
					// thì message không được lưu nên không có gì để so trùng.
					.messageId(correlationId)
					.timeToLive(Duration.ofHours(1))
					.variables(Map.of("userId", userId.toString(), "friendId", friendId.toString(), "correlationId",
							correlationId))
					.send().join();
		}
		catch (ClientException ex) {
			if (!alreadyPublished(ex)) {
				throw ex;
			}
			log.info("Start message for event {} was already accepted by Zeebe, nothing to do", correlationId);
		}
	}

	/**
	 * SDK 8.9 gửi lệnh publish qua REST mặc định, nên bản trùng bị từ chối bằng HTTP 409 (ALREADY_EXISTS); qua gRPC thì là
	 * status ALREADY_EXISTS. Phải nhận ra CẢ HAI: trước đây chỉ nhận gRPC nên lưới an toàn messageId không bao giờ chạy,
	 * và một event trùng bị coi là lỗi (t10 chặn lỗi này).
	 */
	private static boolean alreadyPublished(ClientException ex) {
		if (ex instanceof ClientHttpException http) {
			return http.code() == 409 && String.valueOf(http.getMessage()).contains("ALREADY_EXISTS");
		}
		return ex instanceof ClientStatusException status && status.getStatusCode() == Status.Code.ALREADY_EXISTS;
	}
}
