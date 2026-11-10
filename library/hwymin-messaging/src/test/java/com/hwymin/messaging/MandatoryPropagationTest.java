package com.hwymin.messaging;

import com.hwymin.messaging.event.EventCodec;
import com.hwymin.messaging.inbox.ConsumedEventRepository;
import com.hwymin.messaging.inbox.InboxGuard;
import com.hwymin.messaging.outbox.OutboxEventRepository;
import com.hwymin.messaging.outbox.OutboxRecorder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.support.AbstractPlatformTransactionManager;
import org.springframework.transaction.support.DefaultTransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class MandatoryPropagationTest {

	private AnnotationConfigApplicationContext context;
	private TransactionTemplate inTransaction;
	private OutboxEventRepository outboxEvents;
	private ConsumedEventRepository consumedEvents;
	private OutboxRecorder recorder;
	private InboxGuard guard;

	@BeforeEach
	void startContext() {
		context = new AnnotationConfigApplicationContext(TestConfiguration.class);
		inTransaction = new TransactionTemplate(context.getBean(PlatformTransactionManager.class));
		outboxEvents = context.getBean(OutboxEventRepository.class);
		consumedEvents = context.getBean(ConsumedEventRepository.class);
		recorder = context.getBean(OutboxRecorder.class);
		guard = context.getBean(InboxGuard.class);
	}

	@AfterEach
	void closeContext() {
		context.close();
	}

	@Test
	void recordOutsideATransactionIsRejectedAndWritesNothing() {
		assertThatThrownBy(() -> recorder.record("post", "p1", "post.post.created.v1", "author-1", "payload"))
				.isInstanceOf(IllegalTransactionStateException.class);

		verifyNoInteractions(outboxEvents);
	}

	@Test
	void recordInsideATransactionWritesTheOutboxRow() {
		inTransaction.executeWithoutResult(
				status -> recorder.record("post", "p1", "post.post.created.v1", "author-1", "payload"));

		verify(outboxEvents).save(any());
	}

	@Test
	void firstTimeOutsideATransactionIsRejectedAndWritesNothing() {
		assertThatThrownBy(() -> guard.firstTime(UUID.randomUUID(), "consumer")).isInstanceOf(
				IllegalTransactionStateException.class);

		verifyNoInteractions(consumedEvents);
	}

	@Test
	void firstTimeInsideATransactionReportsTheFirstDelivery() {
		when(consumedEvents.insertIfAbsent(any(), any())).thenReturn(1);

		Boolean first = inTransaction.execute(status -> guard.firstTime(UUID.randomUUID(), "consumer"));

		assertThat(first).isTrue();
	}

	@Configuration(proxyBeanMethods = false)
	@EnableTransactionManagement
	static class TestConfiguration {

		@Bean
		PlatformTransactionManager transactionManager() {
			return new BookkeepingTransactionManager();
		}

		@Bean
		OutboxEventRepository outboxEvents() {
			return mock(OutboxEventRepository.class);
		}

		@Bean
		ConsumedEventRepository consumedEvents() {
			return mock(ConsumedEventRepository.class);
		}

		@Bean
		OutboxRecorder outboxRecorder(OutboxEventRepository repository) {
			return new OutboxRecorder(repository, new EventCodec(JsonMapper.builder().build()));
		}

		@Bean
		InboxGuard inboxGuard(ConsumedEventRepository repository) {
			return new InboxGuard(repository);
		}
	}

	static class BookkeepingTransactionManager extends AbstractPlatformTransactionManager {

		private static final class Transaction {
			boolean active;
		}

		private final Transaction current = new Transaction();

		@Override
		protected Object doGetTransaction() {
			return current;
		}

		@Override
		protected boolean isExistingTransaction(Object transaction) {
			return ((Transaction) transaction).active;
		}

		@Override
		protected void doBegin(Object transaction, TransactionDefinition definition) {
			((Transaction) transaction).active = true;
		}

		@Override
		protected void doCommit(DefaultTransactionStatus status) {
			((Transaction) status.getTransaction()).active = false;
		}

		@Override
		protected void doRollback(DefaultTransactionStatus status) {
			((Transaction) status.getTransaction()).active = false;
		}
	}
}
