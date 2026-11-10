package com.hwymin.feed.application.usecase;

import com.hwymin.feed.domain.port.EngagementReader;
import com.hwymin.feed.domain.port.PostCatalog;
import com.hwymin.feed.domain.port.ProfileDirectory;
import com.hwymin.feed.domain.ranking.Reason;
import com.hwymin.feed.domain.ranking.SocialContext;
import com.hwymin.feed.domain.ranking.Source;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
class FeedHydrator {

	record Row(UUID postId, String source, List<Reason> reasons, SocialContext socialContext, boolean seenBefore) {
	}

	private static final EngagementReader.ReactionSummary NO_REACTIONS = new EngagementReader.ReactionSummary(Map.of(), 0,
			null);

	private final PostCatalog posts;
	private final ProfileDirectory profiles;
	private final EngagementReader engagement;

	FeedHydrator(PostCatalog posts, ProfileDirectory profiles, EngagementReader engagement) {
		this.posts = posts;
		this.profiles = profiles;
		this.engagement = engagement;
	}

	List<FeedPage.Item> hydrate(List<Row> rows, UUID viewerId) {
		if (rows.isEmpty()) {
			return List.of();
		}
		List<UUID> ids = rows.stream().map(Row::postId).toList();
		Map<UUID, PostCatalog.Post> byId = posts.batch(ids).stream()
				.collect(Collectors.toMap(PostCatalog.Post::postId, Function.identity()));
		Map<UUID, ProfileDirectory.Profile> authors = profiles
				.profiles(byId.values().stream().map(PostCatalog.Post::authorId).distinct().toList());
		Map<UUID, EngagementReader.ReactionSummary> reactions = engagement.reactions(ids, viewerId);
		Map<UUID, Integer> comments = engagement.commentCounts(ids);
		List<FeedPage.Item> items = new ArrayList<>(rows.size());
		for (Row row : rows) {
			PostCatalog.Post post = byId.get(row.postId());
			if (post == null || !visible(post, row, viewerId)) {
				continue;
			}
			ProfileDirectory.Profile author = authors.get(post.authorId());
			items.add(new FeedPage.Item(post.postId(),
					new FeedPage.Author(post.authorId(), author == null ? null : author.displayName(),
							author == null ? null : author.avatarUrl()),
					post.content(), post.visibility(), post.media(),
					reactions.getOrDefault(post.postId(), NO_REACTIONS), comments.getOrDefault(post.postId(), 0),
					row.source(), post.createdAt(), row.reasons(), row.socialContext(), row.seenBefore()));
		}
		return items;
	}

	private static boolean visible(PostCatalog.Post post, Row row, UUID viewerId) {
		if (post.authorId().equals(viewerId) || "PUBLIC".equals(post.visibility())) {
			return true;
		}
		return "FRIENDS".equals(post.visibility()) && Source.FRIEND.name().equals(row.source());
	}
}
