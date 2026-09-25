package com.hwymin.messaging.outbox;

import com.hwymin.messaging.event.EventCodec;
import com.hwymin.messaging.event.EventTypes;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * Cách DUY NHẤT để service nghiệp vụ phát event: ghi một dòng outbox_event. Service KHÔNG gửi Kafka trực tiếp.
 * <p>
 * Nếu vừa ghi DB vừa gọi Kafka trong cùng method (dual write) thì một trong hai sẽ có lúc lỗi mà bên kia đã xong:
 * bài viết được lưu nhưng event mất, hoặc event đi mà bài viết bị rollback. Ghi outbox chung transaction với dữ liệu
 * nghiệp vụ thì hai việc thành công hoặc thất bại cùng nhau; việc gửi Kafka để {@link OutboxPublisher} lo.
 */
public class OutboxRecorder {

	private final OutboxEventRepository repository;
	private final EventCodec codec;

	public OutboxRecorder(OutboxEventRepository repository, EventCodec codec) {
		this.repository = repository;
		this.codec = codec;
	}

	/**
	 * MANDATORY: gọi ngoài transaction sẽ ném lỗi ngay, thay vì âm thầm ghi outbox trong một transaction riêng
	 * (làm mất tính nguyên tử với dữ liệu nghiệp vụ mà không ai biết).
	 *
	 * @param eventType    tên event = tên topic, xem {@link EventTypes}
	 * @param partitionKey khoá partition Kafka; các event cùng khoá nằm cùng partition nên giữ đúng thứ tự
	 */
	@Transactional(propagation = Propagation.MANDATORY)
	public OutboxEvent record(String aggregateType, String aggregateId, String eventType, String partitionKey,
			Object payload) {
		OutboxEvent event = new OutboxEvent(aggregateType, aggregateId, EventTypes.requireValid(eventType),
				partitionKey, codec.toJson(payload), Instant.now());
		return repository.save(event);
	}
}
