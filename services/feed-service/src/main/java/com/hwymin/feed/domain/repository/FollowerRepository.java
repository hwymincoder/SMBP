package com.hwymin.feed.domain.repository;

import com.hwymin.feed.domain.entity.Follower;
import com.hwymin.feed.domain.entity.FollowerId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface FollowerRepository extends JpaRepository<Follower, FollowerId> {

	@Query("select f.followerId from Follower f where f.followeeId = :followeeId")
	List<UUID> findFollowerIds(@Param("followeeId") UUID followeeId);

	@Modifying
	@Query(value = """
			INSERT INTO follower (follower_id, followee_id) VALUES (:a, :b), (:b, :a)
			ON CONFLICT DO NOTHING""", nativeQuery = true)
	void addPair(@Param("a") UUID a, @Param("b") UUID b);

	@Modifying
	@Query(value = """
			DELETE FROM follower WHERE (follower_id = :a AND followee_id = :b) OR (follower_id = :b AND followee_id = :a)
			""", nativeQuery = true)
	void removePair(@Param("a") UUID a, @Param("b") UUID b);
}
