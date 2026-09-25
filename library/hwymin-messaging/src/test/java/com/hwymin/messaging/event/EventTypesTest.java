package com.hwymin.messaging.event;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EventTypesTest {

	@ParameterizedTest
	@ValueSource(strings = { "post.post.created.v1", "friend.request.accepted.v2", "feed.entry.removed.v10" })
	void acceptsConvention(String eventType) {
		assertThat(EventTypes.isValid(eventType)).isTrue();
	}

	@ParameterizedTest
	@ValueSource(strings = { "post.created.v1", "post.post.created", "post.post.created.v0", "Post.post.created.v1",
			"post.post.created.1", "post.post.created.v1.extra", "post-post.created.x.v1", "" })
	void rejectsEverythingElse(String eventType) {
		assertThat(EventTypes.isValid(eventType)).isFalse();
	}

	@Test
	void requireValidNamesTheOffendingValue() {
		assertThatThrownBy(() -> EventTypes.requireValid("post.created")).isInstanceOf(IllegalArgumentException.class)
				.hasMessageContaining("post.created");
	}
}
