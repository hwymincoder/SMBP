package com.hwymin.user.infrastructure.messaging;

import com.hwymin.messaging.event.EventCodec;
import com.hwymin.messaging.event.EventEnvelope;
import com.hwymin.user.application.command.FriendshipCreatedCommand;
import com.hwymin.user.application.usecase.MarkExistingUsersUseCase;
import com.hwymin.user.infrastructure.messaging.dto.FriendshipCreated;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
class FriendshipCreatedListener {

	static final String TOPIC = "friend.friendship.created.v1";

	private final EventCodec codec;
	private final MarkExistingUsersUseCase markExisting;

	FriendshipCreatedListener(EventCodec codec, MarkExistingUsersUseCase markExisting) {
		this.codec = codec;
		this.markExisting = markExisting;
	}

	@KafkaListener(topics = TOPIC, groupId = "user-service")
	void onMessage(String message) {
		EventEnvelope envelope = codec.fromJson(message);
		FriendshipCreated event = codec.payloadAs(envelope, FriendshipCreated.class);
		markExisting.onFriendshipCreated(
				new FriendshipCreatedCommand(event.userId(), event.friendId()));
	}
}
