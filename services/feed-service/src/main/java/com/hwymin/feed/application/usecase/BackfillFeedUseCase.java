package com.hwymin.feed.application.usecase;

import com.hwymin.feed.application.command.RankInsertCommand;
import com.hwymin.feed.domain.port.FeedCache;
import com.hwymin.feed.domain.ranking.RankingPolicy;
import com.hwymin.feed.domain.repository.BackfillJobStore;
import com.hwymin.feed.domain.repository.FeedEntryStore;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class BackfillFeedUseCase {

	public record InsertResult(int inserted, int skipped) {
	}

	public static class UserBlockedException extends RuntimeException {

		public UserBlockedException(UUID a, UUID b) {
			super("users " + a + " and " + b + " have blocked each other");
		}
	}

	private final BackfillJobStore jobs;
	private final FeedEntryStore feedEntries;
	private final FeedCache cache;

	public BackfillFeedUseCase(BackfillJobStore jobs, FeedEntryStore feedEntries, FeedCache cache) {
		this.jobs = jobs;
		this.feedEntries = feedEntries;
		this.cache = cache;
	}

	@Transactional
	public InsertResult rankInsert(RankInsertCommand command) {
		UUID jobId = jobs.start(command.friendshipId(), command.userAId(), command.userBId(), command.triggerEventId(),
				command.workflowKey());
		int inserted = 0;
		int skipped = 0;
		for (RankInsertCommand.Direction direction : command.directions()) {
			double affinity = RankingPolicy.affinity(direction.reactionAffinity(), direction.commentAffinity(),
					command.mutualFriends());
			List<RankingPolicy.Ranked> selected = RankingPolicy.select(direction.candidates(), affinity,
					command.rankedAt());
			int written = feedEntries.insertBackfill(direction.userId(), direction.authorId(), selected, jobId);
			inserted += written;
			skipped += selected.size() - written;
		}
		cache.evict(List.of(command.userAId(), command.userBId()));
		return new InsertResult(inserted, skipped);
	}

	@Transactional
	public void confirm(UUID userAId, UUID userBId, long workflowKey) {
		if (jobs.isBlockedBetween(userAId, userBId)) {
			throw new UserBlockedException(userAId, userBId);
		}
		jobs.complete(workflowKey);
	}

	@Transactional
	public int compensate(long workflowKey) {
		Optional<UUID> job = jobs.findByWorkflowKey(workflowKey);
		if (job.isEmpty()) {
			return 0;
		}
		int deleted = feedEntries.deleteByJob(job.get());
		jobs.markCompensated(job.get());
		return deleted;
	}
}
