package com.hwymin.comment.infrastructure.messaging;

import com.hwymin.comment.application.usecase.PostDeletedUseCase;
import com.hwymin.comment.infrastructure.messaging.dto.PostDeleted;
import com.hwymin.messaging.event.EventCodec;
import com.hwymin.messaging.event.EventEnvelope;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
class PostDeletedListener {

	static final String TOPIC = "post.post.deleted.v1";

	private final EventCodec codec;
	private final PostDeletedUseCase postDeleted;

	PostDeletedListener(EventCodec codec, PostDeletedUseCase postDeleted) {
		this.codec = codec;
		this.postDeleted = postDeleted;
	}

	@KafkaListener(topics = TOPIC, groupId = "comment-service")
	void onMessage(String message) {
		EventEnvelope envelope = codec.fromJson(message);
		postDeleted.onPostDeleted(codec.payloadAs(envelope, PostDeleted.class).postId());
	}
}
