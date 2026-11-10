package com.hwymin.interaction.domain.port;

import com.hwymin.interaction.domain.entity.TargetType;

import java.util.Optional;
import java.util.UUID;

public interface TargetLookup {

	Optional<UUID> ownerOf(TargetType type, UUID targetId, UUID viewerId);
}
