package com.hwymin.orchestrator.infrastructure.messaging;

import com.hwymin.messaging.event.EventCodec;
import com.hwymin.messaging.event.EventEnvelope;
import com.hwymin.orchestrator.application.usecase.StartBackfillUseCase;
import com.hwymin.orchestrator.infrastructure.messaging.dto.FriendshipCreated;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
class FriendshipCreatedListener {

	static final String TOPIC = "friend.friendship.created.v1";

	private final EventCodec codec;
	private final StartBackfillUseCase startBackfill;

	FriendshipCreatedListener(EventCodec codec, StartBackfillUseCase startBackfill) {
		this.codec = codec;
		this.startBackfill = startBackfill;
	}

	@KafkaListener(topics = TOPIC, groupId = "friend-backfill-orchestrator")
	void onMessage(String message) {
		EventEnvelope envelope = codec.fromJson(message);
		FriendshipCreated friendship = codec.payloadAs(envelope, FriendshipCreated.class);
		startBackfill.onFriendshipCreated(envelope.eventId(), friendship.userId(), friendship.friendId(),
				friendship.friendshipId());
	}
}
