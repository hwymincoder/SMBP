package com.hwymin.friend.domain.repository;

import com.hwymin.friend.domain.entity.Friendship;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface FriendshipRepository extends JpaRepository<Friendship, UUID> {

	boolean existsByUserIdAndFriendId(UUID userId, UUID friendId);

	@Query("select f.friendId from Friendship f where f.userId = :userId")
	List<UUID> findFriendIds(@Param("userId") UUID userId);

	@Modifying
	@Query("delete from Friendship f where (f.userId = :a and f.friendId = :b) or (f.userId = :b and f.friendId = :a)")
	int deletePair(@Param("a") UUID a, @Param("b") UUID b);

	@Query(value = """
			SELECT count(*) FROM friendship a JOIN friendship b ON a.friend_id = b.friend_id
			WHERE a.user_id = :userId AND b.user_id = :otherId""", nativeQuery = true)
	long countMutual(@Param("userId") UUID userId, @Param("otherId") UUID otherId);

	@Query(value = """
			SELECT * FROM friendship WHERE user_id = :userId
			ORDER BY created_at DESC, id DESC LIMIT :limit""", nativeQuery = true)
	List<Friendship> findPageFirst(@Param("userId") UUID userId, @Param("limit") int limit);

	@Query(value = """
			SELECT * FROM friendship WHERE user_id = :userId AND (created_at, id) < (:beforeAt, :beforeId)
			ORDER BY created_at DESC, id DESC LIMIT :limit""", nativeQuery = true)
	List<Friendship> findPageAfter(@Param("userId") UUID userId, @Param("beforeAt") Instant beforeAt,
			@Param("beforeId") UUID beforeId, @Param("limit") int limit);
}
