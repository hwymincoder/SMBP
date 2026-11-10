package com.hwymin.friend.domain.repository;

import com.hwymin.friend.domain.entity.FriendRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface FriendRequestRepository extends JpaRepository<FriendRequest, UUID> {

	@Query("""
			select count(r) > 0 from FriendRequest r
			where r.status = com.hwymin.friend.domain.entity.RequestStatus.PENDING
			  and ((r.requesterId = :a and r.addresseeId = :b) or (r.requesterId = :b and r.addresseeId = :a))""")
	boolean existsPendingBetween(@Param("a") UUID a, @Param("b") UUID b);

	@Query("""
			select r from FriendRequest r
			where r.status = com.hwymin.friend.domain.entity.RequestStatus.PENDING
			  and ((r.requesterId = :userId and r.addresseeId in :others)
			    or (r.addresseeId = :userId and r.requesterId in :others))""")
	List<FriendRequest> findPendingWith(@Param("userId") UUID userId, @Param("others") Collection<UUID> others);

	@Modifying
	@Query(value = """
			UPDATE friend_request SET status = 'CANCELED', responded_at = now()
			WHERE status = 'PENDING' AND ((requester_id = :a AND addressee_id = :b) OR (requester_id = :b AND addressee_id = :a))
			""", nativeQuery = true)
	void cancelPendingBetween(@Param("a") UUID a, @Param("b") UUID b);

	@Query(value = """
			SELECT * FROM friend_request WHERE addressee_id = :userId AND status = 'PENDING'
			ORDER BY created_at DESC, id DESC LIMIT :limit""", nativeQuery = true)
	List<FriendRequest> findIncomingFirst(@Param("userId") UUID userId, @Param("limit") int limit);

	@Query(value = """
			SELECT * FROM friend_request WHERE addressee_id = :userId AND status = 'PENDING'
			AND (created_at, id) < (:beforeAt, :beforeId)
			ORDER BY created_at DESC, id DESC LIMIT :limit""", nativeQuery = true)
	List<FriendRequest> findIncomingAfter(@Param("userId") UUID userId, @Param("beforeAt") Instant beforeAt,
			@Param("beforeId") UUID beforeId, @Param("limit") int limit);

	@Query(value = """
			SELECT * FROM friend_request WHERE requester_id = :userId AND status = 'PENDING'
			ORDER BY created_at DESC, id DESC LIMIT :limit""", nativeQuery = true)
	List<FriendRequest> findOutgoingFirst(@Param("userId") UUID userId, @Param("limit") int limit);

	@Query(value = """
			SELECT * FROM friend_request WHERE requester_id = :userId AND status = 'PENDING'
			AND (created_at, id) < (:beforeAt, :beforeId)
			ORDER BY created_at DESC, id DESC LIMIT :limit""", nativeQuery = true)
	List<FriendRequest> findOutgoingAfter(@Param("userId") UUID userId, @Param("beforeAt") Instant beforeAt,
			@Param("beforeId") UUID beforeId, @Param("limit") int limit);
}
