package com.hwymin.post.application.usecase;

import com.hwymin.post.domain.entity.Media;
import com.hwymin.post.domain.entity.Post;
import com.hwymin.post.domain.entity.PostMedia;
import com.hwymin.post.domain.repository.MediaRepository;
import com.hwymin.post.domain.repository.PostMediaRepository;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
class PostAssembler {

		private final PostMediaRepository postMedia;
		private final MediaRepository media;

		PostAssembler(PostMediaRepository postMedia, MediaRepository media) {
			this.postMedia = postMedia;
			this.media = media;
		}

		List<PostDetails> details(List<Post> posts) {
			if (posts.isEmpty()) {
				return List.of();
			}
			List<PostMedia> links = postMedia
					.findByPostIdInOrderByPostIdAscDisplayOrderAsc(posts.stream().map(Post::getId).toList());
			Map<UUID, Media> mediaById = media.findAllById(links.stream().map(PostMedia::getMediaId).toList()).stream()
					.collect(Collectors.toMap(Media::getId, Function.identity()));
			Map<UUID, List<Media>> byPost = new HashMap<>();
			for (PostMedia link : links) {
				byPost.computeIfAbsent(link.getPostId(), id -> new ArrayList<>()).add(mediaById.get(link.getMediaId()));
			}
			return posts.stream().map(post -> new PostDetails(post, byPost.getOrDefault(post.getId(), List.of()))).toList();
		}

		PostDetails details(Post post) {
			return details(List.of(post)).getFirst();
		}

		PostPage page(List<Post> rows, int limit) {
			boolean hasMore = rows.size() > limit;
			List<Post> items = hasMore ? rows.subList(0, limit) : rows;
			String next = hasMore ? PostCursor.after(items.getLast()).encode() : null;
			return new PostPage(details(items), next);
		}
}
