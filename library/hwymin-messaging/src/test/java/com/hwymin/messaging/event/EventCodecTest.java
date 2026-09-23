package com.hwymin.messaging.event;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class EventCodecTest {

	record Sample(String name, int size) {
	}

	private final EventCodec codec = new EventCodec(JsonMapper.builder().build());

	@Test
	void envelopeRoundTripsAndKeepsPayloadAsJsonObject() {
		UUID eventId = UUID.randomUUID();
		Instant occurredAt = Instant.parse("2026-01-02T03:04:05Z");
		EventEnvelope envelope = new EventEnvelope(eventId, "post.post.created.v1", "agg-1", occurredAt,
				codec.readTree(codec.toJson(new Sample("a", 3))));

		String json = codec.toJson(envelope);

		// payload là object lồng nhau, không phải chuỗi đã escape; thời gian là chuỗi ISO, không phải số.
		assertThat(json).contains("\"payload\":{\"name\":\"a\",\"size\":3}").contains("\"occurredAt\":\"2026-01-02T03:04:05Z\"");
		EventEnvelope back = codec.fromJson(json);
		assertThat(back).isEqualTo(envelope);
		assertThat(codec.payloadAs(back, Sample.class)).isEqualTo(new Sample("a", 3));
	}
}
