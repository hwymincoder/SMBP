package com.hwymin.friend.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "friend_request")
public class FriendRequest {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@Column(name = "requester_id", nullable = false)
	private UUID requesterId;

	@Column(name = "addressee_id", nullable = false)
	private UUID addresseeId;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private RequestStatus status;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	@Column(name = "responded_at")
	private Instant respondedAt;

	protected FriendRequest() {
	}

	public FriendRequest(UUID requesterId, UUID addresseeId) {
		this.requesterId = requesterId;
		this.addresseeId = addresseeId;
		this.status = RequestStatus.PENDING;
		this.createdAt = Instant.now();
	}

	public void respond(RequestStatus status) {
		this.status = status;
		this.respondedAt = Instant.now();
	}

	public boolean isPending() {
		return status == RequestStatus.PENDING;
	}

	public UUID getId() {
		return id;
	}

	public UUID getRequesterId() {
		return requesterId;
	}

	public UUID getAddresseeId() {
		return addresseeId;
	}

	public RequestStatus getStatus() {
		return status;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}
}
