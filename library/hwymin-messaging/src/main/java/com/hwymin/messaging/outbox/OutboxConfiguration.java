package com.hwymin.messaging.outbox;

import com.hwymin.messaging.event.EventCodec;
import com.hwymin.messaging.event.EventCodecConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;

@Configuration(proxyBeanMethods = false)
@EnableScheduling
@EnableConfigurationProperties(OutboxProperties.class)
@Import(EventCodecConfiguration.class)
public class OutboxConfiguration {

	@Bean
	@ConditionalOnMissingBean
	OutboxRecorder outboxRecorder(OutboxEventRepository repository, EventCodec codec) {
		return new OutboxRecorder(repository, codec);
	}

	@Bean
	OutboxPublisher outboxPublisher(OutboxEventRepository repository, KafkaTemplate<String, String> kafka,
			EventCodec codec, PlatformTransactionManager transactionManager, OutboxProperties properties) {
		return new OutboxPublisher(repository, kafka, codec, new TransactionTemplate(transactionManager), properties,
				Clock.systemUTC());
	}
}
