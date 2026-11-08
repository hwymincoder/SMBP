package com.hwymin.notification.infrastructure.persistence;

import com.hwymin.notification.domain.model.Notification;
import com.hwymin.notification.domain.model.NotificationDraft;
import com.hwymin.notification.domain.model.NotificationType;
import com.hwymin.notification.domain.model.SubjectType;
import com.hwymin.notification.domain.repository.NotificationRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Repository
class JdbcNotificationRepository implements NotificationRepository {

	private static final String COLUMNS = """
			id, recipient_id, last_actor_id, actor_count, type, subject_type, subject_id, payload::text AS payload,
			read_at, created_at, updated_at""";

	private final JdbcTemplate jdbc;
	private final ObjectMapper mapper;
	private final RowMapper<Notification> rows = (rs, i) -> {
		JsonNode payload = rs.getString("payload") == null ? null : parse(rs.getString("payload"));
		Timestamp readAt = rs.getTimestamp("read_at");
		return new Notification(rs.getObject("id", UUID.class), rs.getObject("recipient_id", UUID.class),
				rs.getObject("last_actor_id", UUID.class), rs.getInt("actor_count"),
				NotificationType.valueOf(rs.getString("type")), SubjectType.valueOf(rs.getString("subject_type")),
				rs.getObject("subject_id", UUID.class), text(payload, "actorName"), text(payload, "actorAvatarUrl"),
				readAt == null ? null : readAt.toInstant(), rs.getTimestamp("created_at").toInstant(),
				rs.getTimestamp("updated_at").toInstant());
	};

	JdbcNotificationRepository(JdbcTemplate jdbc, ObjectMapper mapper) {
		this.jdbc = jdbc;
		this.mapper = mapper;
	}

	private JsonNode parse(String json) {
		return mapper.readTree(json);
	}

	private static String text(JsonNode payload, String field) {
		if (payload == null || !payload.hasNonNull(field)) {
			return null;
		}
		return payload.get(field).asString();
	}

	@Override
	public Notification upsert(NotificationDraft draft, String groupKey, String actorName, String actorAvatarUrl) {
		Map<String, String> payload = new LinkedHashMap<>();
		payload.put("actorName", actorName);
		payload.put("actorAvatarUrl", actorAvatarUrl);
		UUID id = jdbc.queryForObject("""
				INSERT INTO notifications (id, recipient_id, last_actor_id, type, subject_type, subject_id, payload, group_key)
				VALUES (?, ?, ?, ?, ?, ?, ?::jsonb, ?)
				ON CONFLICT (group_key) DO UPDATE SET last_actor_id = EXCLUDED.last_actor_id, payload = EXCLUDED.payload,
				    read_at = NULL, updated_at = now()
				RETURNING id""", UUID.class, UUID.randomUUID(), draft.recipientId(), draft.actorId(),
				draft.type().name(), draft.subjectType().name(), draft.subjectId(), mapper.writeValueAsString(payload),
				groupKey);
		jdbc.update("""
				INSERT INTO notification_actors (notification_id, actor_id) VALUES (?, ?)
				ON CONFLICT (notification_id, actor_id) DO NOTHING""", id, draft.actorId());
		jdbc.update("""
				UPDATE notifications SET actor_count =
				    (SELECT count(*) FROM notification_actors WHERE notification_id = ?) WHERE id = ?""", id, id);
		return jdbc.queryForObject("SELECT " + COLUMNS + " FROM notifications WHERE id = ?", rows, id);
	}

	@Override
	public List<Notification> findPage(UUID recipientId, Instant beforeAt, UUID beforeId, int limit) {
		if (beforeAt == null) {
			return jdbc.query("SELECT " + COLUMNS
					+ " FROM notifications WHERE recipient_id = ? ORDER BY updated_at DESC, id DESC LIMIT ?", rows,
					recipientId, limit);
		}
		return jdbc.query("SELECT " + COLUMNS
				+ " FROM notifications WHERE recipient_id = ? AND (updated_at, id) < (?, ?)"
				+ " ORDER BY updated_at DESC, id DESC LIMIT ?", rows, recipientId, Timestamp.from(beforeAt), beforeId,
				limit);
	}

	@Override
	public long countUnread(UUID recipientId) {
		return jdbc.queryForObject("SELECT count(*) FROM notifications WHERE recipient_id = ? AND read_at IS NULL",
				Long.class, recipientId);
	}

	@Override
	public boolean markRead(UUID id, UUID recipientId) {
		return jdbc.update("""
				UPDATE notifications SET read_at = COALESCE(read_at, now()) WHERE id = ? AND recipient_id = ?""", id,
				recipientId) == 1;
	}

	@Override
	public int markAllRead(UUID recipientId) {
		return jdbc.update("UPDATE notifications SET read_at = now() WHERE recipient_id = ? AND read_at IS NULL",
				recipientId);
	}
}
