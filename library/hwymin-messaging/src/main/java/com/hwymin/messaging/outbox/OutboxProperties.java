package com.hwymin.messaging.outbox;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;

/**
 * Cấu hình publisher, prefix riêng {@code hwymin.outbox.*}. Library không có application.yml nên giá trị mặc định nằm ở đây.
 * Lưu ý: {@link OutboxPublisher} lặp lại giá trị mặc định của pollInterval trong placeholder của @Scheduled
 * (annotation không đọc được bean này); đổi một nơi thì đổi cả hai.
 */
@ConfigurationProperties("hwymin.outbox")
public record OutboxProperties(
		/* Số dòng khoá mỗi lượt. Nhỏ thì khoá DB ngắn: các dòng bị giữ khoá suốt thời gian chờ Kafka trả lời. */
		@DefaultValue("50") int batchSize,
		@DefaultValue("PT0.5S") Duration pollInterval,
		@DefaultValue("PT10S") Duration sendTimeout) {
}
