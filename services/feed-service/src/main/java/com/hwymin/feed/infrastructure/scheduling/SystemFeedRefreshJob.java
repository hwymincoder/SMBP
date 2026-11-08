package com.hwymin.feed.infrastructure.scheduling;

import com.hwymin.feed.domain.repository.SystemFeedStore;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
class SystemFeedRefreshJob {

	private final SystemFeedStore systemFeed;

	SystemFeedRefreshJob(SystemFeedStore systemFeed) {
		this.systemFeed = systemFeed;
	}

	@Scheduled(fixedDelayString = "${feed.system-refresh-interval:PT1M}")
	void refresh() {
		systemFeed.refreshScores();
	}
}
