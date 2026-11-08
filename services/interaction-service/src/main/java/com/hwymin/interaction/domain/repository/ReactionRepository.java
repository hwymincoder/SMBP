package com.hwymin.interaction.domain.repository;

import com.hwymin.interaction.domain.entity.Reaction;
import com.hwymin.interaction.domain.entity.TargetType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ReactionRepository extends JpaRepository<Reaction, UUID> {

	interface TypeCount {
		UUID getTargetId();

		String getTargetType();

		String getReactionType();

		long getTotal();
	}

	Optional<Reaction> findByUserIdAndTargetIdAndTargetType(UUID userId, UUID targetId, TargetType targetType);

	List<Reaction> findByUserIdAndTargetIdIn(UUID userId, Collection<UUID> targetIds);

	@Query(value = """
			SELECT target_id AS targetId, target_type AS targetType, reaction_type AS reactionType, count(*) AS total
			FROM reactions WHERE target_id IN (:targetIds)
			GROUP BY target_id, target_type, reaction_type""", nativeQuery = true)
	List<TypeCount> countByTarget(@Param("targetIds") Collection<UUID> targetIds);

	@Query("""
			select count(r) from Reaction r
			where r.userId = :userId and r.targetOwnerId = :ownerId and r.createdAt >= :since""")
	long countAffinity(@Param("userId") UUID userId, @Param("ownerId") UUID ownerId, @Param("since") Instant since);

	@Query(value = """
			SELECT * FROM reactions WHERE target_type = :targetType AND target_id = :targetId
			AND (CAST(:type AS varchar) IS NULL OR reaction_type = CAST(:type AS varchar))
			ORDER BY created_at DESC, id DESC LIMIT :limit""", nativeQuery = true)
	List<Reaction> findPageFirst(@Param("targetType") String targetType, @Param("targetId") UUID targetId,
			@Param("type") String type, @Param("limit") int limit);

	@Query(value = """
			SELECT * FROM reactions WHERE target_type = :targetType AND target_id = :targetId
			AND (CAST(:type AS varchar) IS NULL OR reaction_type = CAST(:type AS varchar))
			AND (created_at, id) < (:beforeAt, :beforeId)
			ORDER BY created_at DESC, id DESC LIMIT :limit""", nativeQuery = true)
	List<Reaction> findPageAfter(@Param("targetType") String targetType, @Param("targetId") UUID targetId,
			@Param("type") String type, @Param("beforeAt") Instant beforeAt, @Param("beforeId") UUID beforeId,
			@Param("limit") int limit);
}
