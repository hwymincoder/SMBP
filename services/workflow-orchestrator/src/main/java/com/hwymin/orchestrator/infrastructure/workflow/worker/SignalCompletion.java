package com.hwymin.orchestrator.infrastructure.workflow.worker;

import com.hwymin.orchestrator.domain.failure.TransientFailure;
import com.hwymin.orchestrator.infrastructure.workflow.JobFailureHandler;
import io.camunda.client.api.response.ActivatedJob;
import io.camunda.client.api.worker.JobClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class SignalCompletion {

	private static final Logger log = LoggerFactory.getLogger(SignalCompletion.class);

	private final JobFailureHandler failures;

	public SignalCompletion(JobFailureHandler failures) {
		this.failures = failures;
	}

	public void onFailure(JobClient client, ActivatedJob job, Exception failure, Map<String, Object> zeroSignal) {
		if (failure instanceof TransientFailure && job.getRetries() > 1) {
			failures.handle(client, job, failure);
			return;
		}
		log.warn("Job {} ({}): ranking signal unavailable, continuing with 0: {}", job.getKey(), job.getElementId(),
				failure.getMessage());
		client.newCompleteCommand(job).variables(zeroSignal).send().join();
	}
}
