package com.hwymin.feed.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.util.UUID;

/** Dữ liệu của CHÍNH feeddb ("u2 theo dõi u1"), không phải bản sao đọc từ service khác. Ở đây chỉ đọc. */
@Entity
@Table(name = "follower")
@IdClass(FollowerId.class)
public class Follower {

	@Id
	@Column(name = "follower_id")
	private UUID followerId;

	@Id
	@Column(name = "followee_id")
	private UUID followeeId;

	protected Follower() {
	}
}
