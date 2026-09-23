package com.hwymin.messaging.inbox;

import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Chống xử lý trùng phía consumer. Kafka và outbox chỉ đảm bảo at-least-once, nên cùng một event có thể đến nhiều lần.
 * <p>
 * Cách dùng: trong CÙNG một @Transactional với việc xử lý nghiệp vụ, gọi {@code firstTime(...)} trước; trả về false
 * thì bỏ qua event. Insert consumed_event và nghiệp vụ chung transaction nên chúng cùng commit hoặc cùng rollback:
 * nghiệp vụ lỗi thì dòng consumed_event cũng mất, và lần giao lại sau đó vẫn được xử lý.
 */
public class InboxGuard {

	private final ConsumedEventRepository repository;

	public InboxGuard(ConsumedEventRepository repository) {
		this.repository = repository;
	}

	/**
	 * MANDATORY: gọi ngoài transaction nghiệp vụ sẽ ném lỗi, vì nếu dòng consumed_event được commit riêng thì
	 * nghiệp vụ lỗi sau đó sẽ bị coi là "đã xử lý" và event bị mất vĩnh viễn.
	 *
	 * @param consumer tên handler (không phải tên service): một event có thể có nhiều handler độc lập
	 * @return true nếu đây là lần xử lý đầu tiên, false nếu đã xử lý rồi
	 */
	@Transactional(propagation = Propagation.MANDATORY)
	public boolean firstTime(UUID eventId, String consumer) {
		return repository.insertIfAbsent(eventId, consumer) == 1;
	}
}
