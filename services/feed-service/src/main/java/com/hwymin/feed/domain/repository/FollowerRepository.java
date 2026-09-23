package com.hwymin.feed.domain.repository;

import com.hwymin.feed.domain.entity.Follower;
import com.hwymin.feed.domain.entity.FollowerId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface FollowerRepository extends JpaRepository<Follower, FollowerId> {

	@Query("select f.followerId from Follower f where f.followeeId = :followeeId")
	List<UUID> findFollowerIds(@Param("followeeId") UUID followeeId);
}
