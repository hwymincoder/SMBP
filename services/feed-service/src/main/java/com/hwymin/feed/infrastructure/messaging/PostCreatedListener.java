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

	// Tên topic là hợp đồng với post-service (post.post.created.v1), cố ý viết lại ở đây thay vì import từ post-service.
	static final String TOPIC = "post.post.created.v1";

	private final EventCodec codec;
	private final FanOutPostCreatedUseCase fanOut;

	PostCreatedListener(EventCodec codec, FanOutPostCreatedUseCase fanOut) {
		this.codec = codec;
		this.fanOut = fanOut;
	}

	// Listener không @Transactional: ranh giới transaction nằm ở FanOutPostCreatedUseCase, và offset chỉ được commit sau
	// khi method này trả về, tức sau khi transaction đã commit (at-least-once; trùng thì InboxGuard bỏ qua).
	// Lưu ý: nếu ném lỗi, container thử lại vài lần rồi BỎ QUA bản ghi (mặc định). Production cần DeadLetterPublishingRecoverer.
	// Việc giải mã JSON (hiểu hợp đồng của post-service) là của tầng này: use case chỉ nhận các giá trị đã giải mã.
	@KafkaListener(topics = TOPIC, groupId = "feed-service")
	void onMessage(String message) {
		EventEnvelope envelope = codec.fromJson(message);
		PostCreated post = codec.payloadAs(envelope, PostCreated.class);
		fanOut.fanOut(new FanOutPostCreatedCommand(envelope.eventId(), post.postId(), post.authorId(), post.createdAt()));
	}
}
