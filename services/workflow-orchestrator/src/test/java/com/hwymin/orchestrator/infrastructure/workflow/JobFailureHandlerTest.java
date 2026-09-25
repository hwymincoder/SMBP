package com.hwymin.orchestrator.infrastructure.workflow;

import com.hwymin.orchestrator.config.BackfillProperties;
import com.hwymin.orchestrator.domain.failure.BusinessFailure;
import com.hwymin.orchestrator.domain.failure.PermanentFailure;
import com.hwymin.orchestrator.domain.failure.TransientFailure;
import io.camunda.client.api.command.FailJobCommandStep1;
import io.camunda.client.api.command.ThrowErrorCommandStep1;
import io.camunda.client.api.response.ActivatedJob;
import io.camunda.client.api.worker.JobClient;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.net.URI;
import java.time.Duration;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Ba nhánh của cây quyết định, kiểm tra riêng (không cần Docker). Nhánh lỗi tạm thời còn có t9 ở messaging-e2e. */
class JobFailureHandlerTest {

	private static final Duration BACKOFF = Duration.ofMillis(500);

	private final JobFailureHandler handler = new JobFailureHandler(new BackfillProperties(URI.create("http://post"),
			URI.create("http://feed"), 20, Duration.ofSeconds(2), Duration.ofSeconds(5), BACKOFF));
	private final JobClient client = mock(JobClient.class, Mockito.RETURNS_DEEP_STUBS);
	private final ActivatedJob job = mock(ActivatedJob.class);

	@Test
	void businessFailureBecomesABpmnErrorAndNeverFailsTheJob() {
		ThrowErrorCommandStep1 throwError = client.newThrowErrorCommand(job);

		handler.handle(client, job, new BusinessFailure("USER_BLOCKED", "user is blocked"));

		verify(throwError).errorCode("USER_BLOCKED");
		verify(client, never()).newFailCommand(any(ActivatedJob.class));
	}

	@Test
	void transientFailureFailsTheJobWithOneRetryLessAndABackoff() {
		when(job.getRetries()).thenReturn(3);
		FailJobCommandStep1 fail = client.newFailCommand(job);

		handler.handle(client, job, new TransientFailure("post-service answered 503"));

		verify(fail).retries(2);
		verify(fail.retries(2)).retryBackoff(BACKOFF);
		verify(client, never()).newThrowErrorCommand(any(ActivatedJob.class));
	}

	@Test
	void transientFailureOnTheLastRetryLeavesZeroSoZeebeRaisesTheIncident() {
		when(job.getRetries()).thenReturn(1);
		FailJobCommandStep1 fail = client.newFailCommand(job);

		handler.handle(client, job, new TransientFailure("timeout"));

		verify(fail).retries(0);
	}

	@Test
	void permanentFailureFailsTheJobWithZeroRetriesAtOnce() {
		when(job.getRetries()).thenReturn(3);
		FailJobCommandStep1 fail = client.newFailCommand(job);

		handler.handle(client, job, new PermanentFailure("post-service answered 400"));

		verify(fail).retries(0);
		verify(client, never()).newThrowErrorCommand(any(ActivatedJob.class));
	}

	@Test
	void anUnexpectedExceptionIsTreatedAsAPermanentBugNotRetried() {
		when(job.getRetries()).thenReturn(3);
		FailJobCommandStep1 fail = client.newFailCommand(job);

		handler.handle(client, job, new NullPointerException("a bug"));

		verify(fail).retries(0);
		verify(client, never()).newThrowErrorCommand(any(ActivatedJob.class));
	}
}
