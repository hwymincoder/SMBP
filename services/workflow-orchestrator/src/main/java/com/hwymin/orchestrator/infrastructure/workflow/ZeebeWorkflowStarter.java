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
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Component
public class ZeebeWorkflowStarter implements WorkflowStarter {

	private static final Logger log = LoggerFactory.getLogger(ZeebeWorkflowStarter.class);

	static final String START_MESSAGE = "friendship-created";

	private final CamundaClient zeebe;

	ZeebeWorkflowStarter(CamundaClient zeebe) {
		this.zeebe = zeebe;
	}

	@Override
	public void startBackfill(UUID userId, UUID friendId, UUID friendshipId, UUID requestId) {
		String correlationId = requestId.toString();
		Map<String, Object> variables = new HashMap<>();
		variables.put("userId", userId.toString());
		variables.put("friendId", friendId.toString());
		variables.put("correlationId", correlationId);
		if (friendshipId != null) {
			variables.put("friendshipId", friendshipId.toString());
		}
		try {
			zeebe.newPublishMessageCommand()
					.messageName(START_MESSAGE)
					.correlationKey(correlationId)
					.messageId(correlationId)
					.timeToLive(Duration.ofHours(1))
					.variables(variables)
					.send().join();
		}
		catch (ClientException ex) {
			if (!alreadyPublished(ex)) {
				throw ex;
			}
			log.info("Start message for event {} was already accepted by Zeebe, nothing to do", correlationId);
		}
	}

	private static boolean alreadyPublished(ClientException ex) {
		if (ex instanceof ClientHttpException http) {
			return http.code() == 409 && String.valueOf(http.getMessage()).contains("ALREADY_EXISTS");
		}
		return ex instanceof ClientStatusException status && status.getStatusCode() == Status.Code.ALREADY_EXISTS;
	}
}
