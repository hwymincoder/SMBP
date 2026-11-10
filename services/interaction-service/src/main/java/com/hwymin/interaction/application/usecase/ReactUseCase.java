package com.hwymin.interaction.application.usecase;

import com.hwymin.interaction.application.exception.ServiceException;
import com.hwymin.interaction.domain.entity.Reaction;
import com.hwymin.interaction.domain.entity.ReactionType;
import com.hwymin.interaction.domain.entity.TargetType;
import com.hwymin.interaction.domain.event.ReactionEventPayload;
import com.hwymin.interaction.domain.port.TargetLookup;
import com.hwymin.interaction.domain.repository.ReactionRepository;
import com.hwymin.messaging.outbox.OutboxRecorder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Service
public class ReactUseCase {

	static final String REACTION_CREATED = "interaction.reaction.created.v1";
	static final String REACTION_REMOVED = "interaction.reaction.removed.v1";

	public record Result(TargetType targetType, UUID targetId, ReactionType reactionType) {
	}

	private final ReactionRepository reactions;
	private final TargetLookup targets;
	private final OutboxRecorder outbox;

	public ReactUseCase(ReactionRepository reactions, TargetLookup targets, OutboxRecorder outbox) {
		this.reactions = reactions;
		this.targets = targets;
		this.outbox = outbox;
	}

	@Transactional
	public Result react(UUID userId, TargetType targetType, UUID targetId, ReactionType reactionType) {
		Optional<Reaction> existing = reactions.findByUserIdAndTargetIdAndTargetType(userId, targetId, targetType);
		if (existing.isEmpty()) {
			UUID owner = targets.ownerOf(targetType, targetId, userId)
					.orElseThrow(() -> new ServiceException(404, "TARGET_NOT_FOUND", "target not found"));
			Reaction created = reactions.save(new Reaction(userId, targetType, targetId, owner, reactionType));
			record(created, REACTION_CREATED);
			return new Result(targetType, targetId, reactionType);
		}
		Reaction reaction = existing.get();
		if (reaction.getReactionType() == reactionType) {
			reactions.delete(reaction);
			record(reaction, REACTION_REMOVED);
			return new Result(targetType, targetId, null);
		}
		reaction.change(reactionType);
		return new Result(targetType, targetId, reactionType);
	}

	private void record(Reaction reaction, String eventType) {
		outbox.record("reaction", reaction.getId().toString(), eventType, reaction.getTargetId().toString(),
				new ReactionEventPayload(reaction.getId(), reaction.getUserId(), reaction.getTargetType().name(),
						reaction.getTargetId(), reaction.getTargetOwnerId(), reaction.getReactionType().name(),
						Instant.now()));
	}
}
