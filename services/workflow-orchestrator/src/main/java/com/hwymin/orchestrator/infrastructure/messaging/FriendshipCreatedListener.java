package com.hwymin.orchestrator.infrastructure.messaging;

import com.hwymin.orchestrator.application.usecase.StartBackfillUseCase;
import com.hwymin.orchestrator.infrastructure.messaging.dto.FriendshipCreated;
import com.hwymin.messaging.event.EventCodec;
import com.hwymin.messaging.event.EventEnvelope;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
class FriendshipCreatedListener {

	// Tên topic là hợp đồng với friend-service (chưa có), cố ý viết lại ở đây thay vì import.
	static final String TOPIC = "friend.friendship.created.v1";

	private final EventCodec codec;
	private final StartBackfillUseCase startBackfill;

	FriendshipCreatedListener(EventCodec codec, StartBackfillUseCase startBackfill) {
		this.codec = codec;
		this.startBackfill = startBackfill;
	}

	// Listener không @Transactional: ranh giới transaction nằm ở StartBackfillUseCase. Lỗi thì container thử lại vài lần
	// rồi BỎ QUA bản ghi (mặc định); production cần DeadLetterPublishingRecoverer để không mất event khi Zeebe tắt lâu.
	// Việc giải mã JSON (hiểu hợp đồng của friend-service) là của tầng này: use case chỉ nhận các giá trị đã giải mã.
	// groupId cố ý giữ nguyên "friend-backfill-orchestrator" dù service đã đổi tên: đây là group id Kafka đã dùng
	// trong thực tế, đổi nó sẽ làm mất offset đã commit (Kafka coi là consumer group MỚI, có thể đọc lại/bỏ sót event).
	@KafkaListener(topics = TOPIC, groupId = "friend-backfill-orchestrator")
	void onMessage(String message) {
		EventEnvelope envelope = codec.fromJson(message);
		FriendshipCreated friendship = codec.payloadAs(envelope, FriendshipCreated.class);
		startBackfill.onFriendshipCreated(envelope.eventId(), friendship.userId(), friendship.friendId());
	}
}
