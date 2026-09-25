package com.hwymin.messaging.event;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.ObjectMapper;

/** Được OutboxConfiguration và InboxConfiguration cùng import; service có thể tự khai báo EventCodec để thay thế. */
@Configuration(proxyBeanMethods = false)
public class EventCodecConfiguration {

	@Bean
	@ConditionalOnMissingBean
	EventCodec eventCodec(ObjectMapper mapper) {
		return new EventCodec(mapper);
	}
}
