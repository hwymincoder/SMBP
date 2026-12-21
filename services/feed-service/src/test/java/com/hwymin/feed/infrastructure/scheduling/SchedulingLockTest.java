package com.hwymin.feed.infrastructure.scheduling;

import com.hwymin.feed.application.usecase.PostStatsSyncUseCase;
import com.hwymin.feed.application.usecase.TrainRankingModelUseCase;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import javax.sql.DataSource;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Chạy nhiều pod: tác vụ định kỳ chỉ được MỘT pod chạy mỗi lượt. Postgres thật, đủ migration Flyway của feed-service,
 * gọi qua proxy Spring thật (annotation @SchedulerLock + bảng shedlock).
 */
@Testcontainers
class SchedulingLockTest {

	@Container
	static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:16-alpine").withDatabaseName("feeddb");

	private static DataSource dataSource;

	@BeforeAll
	static void migrate() {
		dataSource = new DriverManagerDataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
		// Chạy toàn bộ migration của service (V1..V5): V5 tạo bảng shedlock phải chạy được cùng các bản cũ.
		Flyway.configure().dataSource(dataSource).locations("classpath:db/migration/feed").load().migrate();
	}

	@Test
	void twoPodsRunningTheJobAtTheSameTimeExecuteItOnce() {
		PostStatsSyncUseCase sync = mock(PostStatsSyncUseCase.class);
		CountDownLatch insideJob = new CountDownLatch(1);
		when(sync.syncBatch()).thenAnswer(invocation -> {
			insideJob.countDown();
			Thread.sleep(1_000);       // giữ khoá trong lúc pod kia cũng tới giờ chạy
			return 0;
		});

		contextWith(sync, mock(TrainRankingModelUseCase.class)).run(ctx -> {
			RankingJobs podA = ctx.getBean(RankingJobs.class);
			RankingJobs podB = ctx.getBean(RankingJobs.class);   // cùng khoá trong DB = 2 pod thật dùng chung Postgres
			ExecutorService threads = Executors.newFixedThreadPool(2);
			threads.submit(podA::syncPostStats);
			assertThat(insideJob.await(10, TimeUnit.SECONDS)).isTrue();
			threads.submit(podB::syncPostStats).get(10, TimeUnit.SECONDS);
			threads.shutdown();
			assertThat(threads.awaitTermination(10, TimeUnit.SECONDS)).isTrue();
		});

		verify(sync, times(1)).syncBatch();
		assertThat(lockRow("feed.ranking.sync-post-stats")).isEqualTo(1);
	}

	@Test
	void trainingRightAfterAnotherPodFinishedIsSkipped() {
		TrainRankingModelUseCase training = mock(TrainRankingModelUseCase.class);
		when(training.train()).thenReturn(List.of());

		contextWith(mock(PostStatsSyncUseCase.class), training).run(ctx -> {
			RankingJobs jobs = ctx.getBean(RankingJobs.class);
			jobs.trainModel();
			jobs.trainModel();      // lockAtLeastFor = 1 phút: lượt ngay sau đó bị bỏ qua
		});

		verify(training, times(1)).train();
	}

	private static ApplicationContextRunner contextWith(PostStatsSyncUseCase sync, TrainRankingModelUseCase training) {
		return new ApplicationContextRunner()
				.withUserConfiguration(SchedulingLockConfig.class, RankingJobs.class)
				.withBean(DataSource.class, () -> dataSource)
				.withBean(PostStatsSyncUseCase.class, () -> sync)
				.withBean(TrainRankingModelUseCase.class, () -> training);
	}

	private static Integer lockRow(String name) {
		return new JdbcTemplate(dataSource).queryForObject("SELECT count(*) FROM shedlock WHERE name = ?", Integer.class, name);
	}
}
