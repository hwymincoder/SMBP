package com.hwymin.orchestrator.infrastructure.workflow;

import com.hwymin.orchestrator.config.BackfillProperties;
import com.hwymin.orchestrator.domain.failure.BusinessFailure;
import com.hwymin.orchestrator.domain.failure.TransientFailure;
import io.camunda.client.api.response.ActivatedJob;
import io.camunda.client.api.worker.JobClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class JobFailureHandler {

	private static final Logger log = LoggerFactory.getLogger(JobFailureHandler.class);

	private final BackfillProperties properties;

	public JobFailureHandler(BackfillProperties properties) {
		this.properties = properties;
	}

	public void handle(JobClient client, ActivatedJob job, Exception failure) {
		if (failure instanceof BusinessFailure business) {
			log.info("Job {} ({}): business error {}: {}", job.getKey(), job.getElementId(), business.errorCode(),
					business.getMessage());
			client.newThrowErrorCommand(job).errorCode(business.errorCode()).errorMessage(business.getMessage()).send()
					.join();
		}
		else if (failure instanceof TransientFailure) {
			int remaining = Math.max(0, job.getRetries() - 1);
			log.warn("Job {} ({}): transient failure, {} retries left: {}", job.getKey(), job.getElementId(), remaining,
					failure.getMessage());
			client.newFailCommand(job).retries(remaining).retryBackoff(properties.retryBackoff())
					.errorMessage(failure.getMessage()).send().join();
		}
		else {
			log.error("Job {} ({}): permanent failure, raising incident: {}", job.getKey(), job.getElementId(),
					failure.toString());
			client.newFailCommand(job).retries(0).errorMessage(String.valueOf(failure.getMessage())).send().join();
		}
	}
}
