package com.hwymin.feed.application.usecase;

import com.hwymin.feed.domain.port.EngagementReader;
import com.hwymin.feed.domain.port.PostCatalog;
import com.hwymin.feed.domain.ranking.EngagementBait;
import com.hwymin.feed.domain.ranking.PostFormat;
import com.hwymin.feed.domain.repository.FeedEntryStore;
import com.hwymin.feed.domain.repository.RankingSignalStore;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class PostStatsSyncUseCase {

	static final int BATCH = 100;
	private static final UUID NOBODY = new UUID(0, 0);

	private final RankingSignalStore signals;
	private final PostCatalog posts;
	private final EngagementReader engagement;
	private final FeedEntryStore feedEntries;

	public PostStatsSyncUseCase(RankingSignalStore signals, PostCatalog posts, EngagementReader engagement,
			FeedEntryStore feedEntries) {
		this.signals = signals;
		this.posts = posts;
		this.engagement = engagement;
		this.feedEntries = feedEntries;
	}

	@Transactional
	public int syncBatch() {
		List<UUID> ids = signals.unsyncedPosts(BATCH);
		if (ids.isEmpty()) {
			return 0;
		}
		List<PostCatalog.Post> found = posts.batch(ids);
		Map<UUID, EngagementReader.ReactionSummary> reactions = engagement.reactions(ids, NOBODY);
		Map<UUID, Integer> comments = engagement.commentCounts(ids);
		for (PostCatalog.Post post : found) {
			int media = post.media() == null ? 0 : post.media().size();
			String content = post.content();
			signals.syncPost(new RankingSignalStore.PostMeta(post.postId(), post.authorId(), post.visibility(),
					post.createdAt(), media, content == null ? 0 : content.length(), PostFormat.of(media).name(),
					EngagementBait.detect(content)),
					reactions.containsKey(post.postId()) ? reactions.get(post.postId()).total() : 0,
					comments.getOrDefault(post.postId(), 0));
		}
		Set<UUID> present = found.stream().map(PostCatalog.Post::postId).collect(Collectors.toSet());
		ids.stream().filter(id -> !present.contains(id)).forEach(id -> {
			signals.deletePost(id);
			feedEntries.deleteByPost(id);
		});
		return ids.size();
	}
}
