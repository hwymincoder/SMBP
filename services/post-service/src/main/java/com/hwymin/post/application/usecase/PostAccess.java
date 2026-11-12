package com.hwymin.post.application.usecase;

import com.hwymin.post.domain.entity.Post;
import com.hwymin.post.domain.entity.Visibility;
import com.hwymin.post.domain.port.RelationshipPort;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
public class PostAccess {

		private final RelationshipPort relationships;

		public PostAccess(RelationshipPort relationships) {
			this.relationships = relationships;
		}

		public boolean canView(Post post, UUID viewerId) {
			if (!post.isActive()) {
				return false;
			}
			if (post.isAuthor(viewerId)) {
				return true;
			}
			if (post.getVisibility() == Visibility.PRIVATE) {
				return false;
			}
			RelationshipPort.Relationship relationship = relationships.between(viewerId, post.getAuthorId());
			if (relationship.blocked()) {
				return false;
			}
			return post.getVisibility() == Visibility.PUBLIC || relationship.friends();
		}

		public List<String> visibleLevels(UUID authorId, UUID viewerId) {
			if (authorId.equals(viewerId)) {
				return List.of(Visibility.PUBLIC.name(), Visibility.FRIENDS.name(), Visibility.PRIVATE.name());
			}
			RelationshipPort.Relationship relationship = relationships.between(viewerId, authorId);
			if (relationship.blocked()) {
				return List.of();
			}
			return relationship.friends() ? List.of(Visibility.PUBLIC.name(), Visibility.FRIENDS.name())
					: List.of(Visibility.PUBLIC.name());
		}
}
