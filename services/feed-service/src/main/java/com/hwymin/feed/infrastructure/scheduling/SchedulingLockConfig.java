package com.hwymin.feed.infrastructure.scheduling;

import net.javacrumbs.shedlock.core.LockProvider;
import net.javacrumbs.shedlock.provider.jdbctemplate.JdbcTemplateLockProvider;
import net.javacrumbs.shedlock.spring.annotation.EnableSchedulerLock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;

/**
 * Khoá cho tác vụ {@code @Scheduled} khi feed-service chạy nhiều pod: tác vụ có {@code @SchedulerLock} chỉ chạy trên
 * MỘT pod tại một thời điểm, các pod khác bỏ qua lượt đó. Khoá lưu ở bảng {@code shedlock} (Flyway V5).
 * <p>
 * Thời gian khoá tính theo đồng hồ của Postgres ({@code usingDbTime}), không theo đồng hồ từng pod, nên pod lệch giờ
 * không giành khoá sai. Pod giữ khoá chết giữa chừng thì khoá tự hết hạn sau {@code lockAtMostFor}.
 */
@Configuration(proxyBeanMethods = false)
@EnableSchedulerLock(defaultLockAtMostFor = "PT30M")
class SchedulingLockConfig {

	@Bean
	LockProvider lockProvider(DataSource dataSource) {
		return new JdbcTemplateLockProvider(JdbcTemplateLockProvider.Configuration.builder()
				.withJdbcTemplate(new JdbcTemplate(dataSource))
				.usingDbTime()
				.build());
	}
}
