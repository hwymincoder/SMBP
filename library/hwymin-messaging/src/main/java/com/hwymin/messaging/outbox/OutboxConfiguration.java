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

/**
 * Bật phía PRODUCER: service nào phát event thì @Import class này (consumer thì không). Cố ý không dùng
 * auto-configuration: service phải tự chọn, và tự khai báo entity/repository của outbox (xem class Application mẫu).
 */
@Configuration(proxyBeanMethods = false)
@EnableScheduling
@EnableConfigurationProperties(OutboxProperties.class)
@Import(EventCodecConfiguration.class)
public class OutboxConfiguration {

	/** Có @ConditionalOnMissingBean để service (hoặc test) thay được bằng bản của mình. */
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
