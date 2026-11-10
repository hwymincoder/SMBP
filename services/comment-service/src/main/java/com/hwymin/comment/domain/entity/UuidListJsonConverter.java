package com.hwymin.comment.domain.entity;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.UUID;

/** List&lt;UUID&gt; &lt;-&gt; mảng JSON trong cột jsonb (comments.mentions). */
@Converter
class UuidListJsonConverter implements AttributeConverter<List<UUID>, String> {

	private static final JsonMapper JSON = JsonMapper.builder().build();
	private static final TypeReference<List<UUID>> UUID_LIST = new TypeReference<>() {
	};

	@Override
	public String convertToDatabaseColumn(List<UUID> ids) {
		return JSON.writeValueAsString(ids == null ? List.of() : ids);
	}

	@Override
	public List<UUID> convertToEntityAttribute(String json) {
		return json == null ? List.of() : List.copyOf(JSON.readValue(json, UUID_LIST));
	}
}
