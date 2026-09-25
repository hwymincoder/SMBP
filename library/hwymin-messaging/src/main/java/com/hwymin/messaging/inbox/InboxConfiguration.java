package com.hwymin.messaging.inbox;

import com.hwymin.messaging.event.EventCodecConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

/** Bật phía CONSUMER: service nào nhận event thì @Import class này (producer thì không). */
@Configuration(proxyBeanMethods = false)
@Import(EventCodecConfiguration.class)
public class InboxConfiguration {

	@Bean
	@ConditionalOnMissingBean
	InboxGuard inboxGuard(ConsumedEventRepository repository) {
		return new InboxGuard(repository);
	}
}
