package com.hwymin.post.infrastructure.client;

import com.hwymin.post.application.exception.ServiceException;
import com.hwymin.post.domain.port.RelationshipPort;
import feign.FeignException;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * Adapter from the {@link RelationshipPort} port to friend-service, over OpenFeign.
 *
 * <p>Every failure (connection refused, timeout, any non-2xx status, unreadable body) becomes
 * {@code 503 DEPENDENCY_UNAVAILABLE}, the same contract the previous RestClient version had.
 */
@Component
class FriendServiceClient implements RelationshipPort {

		private static final String DEPENDENCY = "friend-service";

		private final FriendFeignClient friends;

		FriendServiceClient(FriendFeignClient friends) {
			this.friends = friends;
		}

		@Override
		public Relationship between(UUID userId, UUID otherId) {
			Relationship relationship;
			try {
				relationship = friends.relationship(userId, otherId);
			}
			catch (FeignException ex) {
				throw ServiceException.unavailable(DEPENDENCY);
			}
			if (relationship == null) {
				throw ServiceException.unavailable(DEPENDENCY);
			}
			return relationship;
		}

		@Override
		public List<UUID> friendIds(UUID userId) {
			FriendFeignClient.FriendIds body;
			try {
				body = friends.friendIds(userId);
			}
			catch (FeignException ex) {
				throw ServiceException.unavailable(DEPENDENCY);
			}
			if (body == null || body.friendIds() == null) {
				throw ServiceException.unavailable(DEPENDENCY);
			}
			return body.friendIds();
		}
 }
