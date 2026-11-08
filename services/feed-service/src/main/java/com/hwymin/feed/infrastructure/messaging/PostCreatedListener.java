package com.hwymin.feed.infrastructure.messaging;

import com.hwymin.feed.application.command.FanOutPostCreatedCommand;
import com.hwymin.feed.application.usecase.FanOutPostCreatedUseCase;
import com.hwymin.feed.infrastructure.messaging.dto.PostCreated;
import com.hwymin.messaging.event.EventCodec;
import com.hwymin.messaging.event.EventEnvelope;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
class PostCreatedListener {

	static final String TOPIC = "post.post.created.v1";

	private final EventCodec codec;
	private final FanOutPostCreatedUseCase fanOut;

	PostCreatedListener(EventCodec codec, FanOutPostCreatedUseCase fanOut) {
		this.codec = codec;
		this.fanOut = fanOut;
	}

	@KafkaListener(topics = TOPIC, groupId = "feed-service")
	void onMessage(String message) {
		EventEnvelope envelope = codec.fromJson(message);
		PostCreated post = codec.payloadAs(envelope, PostCreated.class);
		fanOut.fanOut(new FanOutPostCreatedCommand(envelope.eventId(), post.postId(), post.authorId(), post.visibility(),
				post.createdAt()));
	}
}
