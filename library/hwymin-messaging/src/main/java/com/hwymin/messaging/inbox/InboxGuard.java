package com.hwymin.messaging.inbox;

import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

public class InboxGuard {

	private final ConsumedEventRepository repository;

	public InboxGuard(ConsumedEventRepository repository) {
		this.repository = repository;
	}

	@Transactional(propagation = Propagation.MANDATORY)
	public boolean firstTime(UUID eventId, String consumer) {
		return repository.insertIfAbsent(eventId, consumer) == 1;
	}
}
