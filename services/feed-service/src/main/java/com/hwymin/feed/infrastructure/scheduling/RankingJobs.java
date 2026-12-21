package com.hwymin.feed.infrastructure.scheduling;

import com.hwymin.feed.application.usecase.PostStatsSyncUseCase;
import com.hwymin.feed.application.usecase.TrainRankingModelUseCase;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Tác vụ định kỳ của bảng tin. Chạy nhiều pod (KEDA) thì mỗi tác vụ chỉ MỘT pod chạy mỗi lượt nhờ {@code @SchedulerLock}
 * (xem {@link SchedulingLockConfig}):
 * <ul>
 * <li>lockAtMostFor: pod chết giữa chừng thì khoá tự nhả sau thời gian này;</li>
 * <li>lockAtLeastFor: giữ khoá tối thiểu, để pod có đồng hồ lệch không chạy lại ngay sau pod vừa xong.</li>
 * </ul>
 * Method để public: khoá được gắn qua Spring AOP proxy.
 */
@Component
class RankingJobs {

	private static final Logger log = LoggerFactory.getLogger(RankingJobs.class);

	private final PostStatsSyncUseCase sync;
	private final TrainRankingModelUseCase training;

	RankingJobs(PostStatsSyncUseCase sync, TrainRankingModelUseCase training) {
		this.sync = sync;
		this.training = training;
	}

	@Scheduled(initialDelayString = "${feed.ranking.sync-initial-delay:PT30S}",
			fixedDelayString = "${feed.ranking.sync-interval:PT1M}")
	@SchedulerLock(name = "feed.ranking.sync-post-stats", lockAtMostFor = "PT5M", lockAtLeastFor = "PT20S")
	public void syncPostStats() {
		try {
			int synced = sync.syncBatch();
			if (synced > 0) {
				log.info("Synced ranking stats for {} posts", synced);
			}
		}
		catch (RuntimeException ex) {
			log.warn("Post stats sync failed: {}", ex.toString());
		}
	}

	@Scheduled(initialDelayString = "${feed.ranking.train-initial-delay:PT2M}",
			fixedDelayString = "${feed.ranking.train-interval:PT15M}")
	@SchedulerLock(name = "feed.ranking.train-model", lockAtMostFor = "PT30M", lockAtLeastFor = "PT1M")
	public void trainModel() {
		try {
			training.train().forEach(r -> log.info("Ranking head {}: samples={} positives={} trained={} activated={}",
					r.head(), r.samples(), r.positives(), r.trained(), r.activated()));
		}
		catch (RuntimeException ex) {
			log.warn("Ranking model training failed: {}", ex.toString());
		}
	}
}
