package com.hwymin.messaging.event;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

public class EventCodec {

	private final ObjectMapper mapper;

	public EventCodec(ObjectMapper mapper) {
		this.mapper = mapper;
	}

	public String toJson(Object value) {
		return mapper.writeValueAsString(value);
	}

	public JsonNode readTree(String json) {
		return mapper.readTree(json);
	}

	public EventEnvelope fromJson(String json) {
		return mapper.readValue(json, EventEnvelope.class);
	}

	public <T> T payloadAs(EventEnvelope envelope, Class<T> type) {
		return mapper.treeToValue(envelope.payload(), type);
	}
}
