package com.hwymin.friend.domain.repository;

import com.hwymin.friend.domain.entity.UserBlock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface UserBlockRepository extends JpaRepository<UserBlock, UUID> {

	boolean existsByBlockerIdAndBlockedId(UUID blockerId, UUID blockedId);

	@Query("""
			select count(b) > 0 from UserBlock b
			where (b.blockerId = :a and b.blockedId = :b) or (b.blockerId = :b and b.blockedId = :a)""")
	boolean existsBetween(@Param("a") UUID a, @Param("b") UUID b);

	@Query("""
			select b from UserBlock b
			where (b.blockerId = :userId and b.blockedId in :others)
			   or (b.blockedId = :userId and b.blockerId in :others)""")
	List<UserBlock> findInvolving(@Param("userId") UUID userId, @Param("others") Collection<UUID> others);

	List<UserBlock> findByBlockerIdOrderByCreatedAtDesc(UUID blockerId);

	/** Ids of the users who have blocked {@code blockedId} (one direction only: they are hidden from it). */
	@Query("select b.blockerId from UserBlock b where b.blockedId = :blockedId")
	List<UUID> findBlockerIds(@Param("blockedId") UUID blockedId);

	@Modifying
	@Query("delete from UserBlock b where b.blockerId = :blockerId and b.blockedId = :blockedId")
	int deleteBlock(@Param("blockerId") UUID blockerId, @Param("blockedId") UUID blockedId);
}
