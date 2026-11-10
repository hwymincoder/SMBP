package com.hwymin.interaction.application.usecase;

import com.hwymin.interaction.application.exception.ServiceException;
import com.hwymin.interaction.domain.entity.Reaction;
import com.hwymin.interaction.domain.entity.TargetType;
import com.hwymin.interaction.domain.repository.ReactionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class ReadReactionsUseCase {

	public record Target(TargetType targetType, UUID targetId) {
	}

	public record TargetSummary(TargetType targetType, UUID targetId, Map<String, Long> counts, long total,
			String viewerReaction) {
	}

	public record ReactionPage(List<Reaction> items, String nextCursor) {
	}

	private final ReactionRepository reactions;

	public ReadReactionsUseCase(ReactionRepository reactions) {
		this.reactions = reactions;
	}

	@Transactional(readOnly = true)
	public List<TargetSummary> summary(Collection<Target> targets, UUID viewerId) {
		if (targets.isEmpty()) {
			return List.of();
		}
		List<UUID> ids = targets.stream().map(Target::targetId).distinct().toList();
		Map<Target, Map<String, Long>> counts = new HashMap<>();
		for (ReactionRepository.TypeCount row : reactions.countByTarget(ids)) {
			counts.computeIfAbsent(new Target(TargetType.valueOf(row.getTargetType()), row.getTargetId()),
					t -> new LinkedHashMap<>()).put(row.getReactionType(), row.getTotal());
		}
		Map<Target, String> own = new HashMap<>();
		if (viewerId != null) {
			for (Reaction reaction : reactions.findByUserIdAndTargetIdIn(viewerId, ids)) {
				own.put(new Target(reaction.getTargetType(), reaction.getTargetId()), reaction.getReactionType().name());
			}
		}
		List<TargetSummary> result = new ArrayList<>(targets.size());
		for (Target target : targets) {
			Map<String, Long> byType = counts.getOrDefault(target, Map.of());
			result.add(new TargetSummary(target.targetType(), target.targetId(), byType,
					byType.values().stream().mapToLong(Long::longValue).sum(), own.get(target)));
		}
		return result;
	}

	@Transactional(readOnly = true)
	public ReactionPage list(TargetType targetType, UUID targetId, String type, String cursor, int limit) {
		List<Reaction> rows;
		if (cursor == null) {
			rows = reactions.findPageFirst(targetType.name(), targetId, type, limit + 1);
		}
		else {
			Cursor after = Cursor.decode(cursor);
			rows = reactions.findPageAfter(targetType.name(), targetId, type, after.at(), after.id(), limit + 1);
		}
		boolean hasMore = rows.size() > limit;
		List<Reaction> items = hasMore ? rows.subList(0, limit) : rows;
		String next = hasMore ? new Cursor(items.getLast().getCreatedAt(), items.getLast().getId()).encode() : null;
		return new ReactionPage(items, next);
	}

	@Transactional(readOnly = true)
	public long affinity(UUID userId, UUID authorId, int days) {
		return reactions.countAffinity(userId, authorId, Instant.now().minus(Duration.ofDays(days)));
	}

	private record Cursor(Instant at, UUID id) {

		String encode() {
			return Base64.getUrlEncoder().withoutPadding()
					.encodeToString((at + "|" + id).getBytes(StandardCharsets.UTF_8));
		}

		static Cursor decode(String encoded) {
			try {
				String raw = new String(Base64.getUrlDecoder().decode(encoded), StandardCharsets.UTF_8);
				int separator = raw.indexOf('|');
				return new Cursor(Instant.parse(raw.substring(0, separator)), UUID.fromString(raw.substring(separator + 1)));
			}
			catch (RuntimeException ex) {
				throw new ServiceException(400, "INVALID_CURSOR", "cursor is invalid");
			}
		}
	}
}
