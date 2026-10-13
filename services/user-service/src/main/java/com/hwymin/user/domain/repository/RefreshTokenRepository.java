package com.hwymin.user.domain.repository;

import com.hwymin.user.domain.entity.RefreshToken;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, UUID> {

	/** Khoá dòng (SELECT ... FOR UPDATE): hai request làm mới cùng một token thì chỉ một cái đổi được, cái kia thấy đã thu hồi. */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	Optional<RefreshToken> findByTokenHash(String tokenHash);

	/** Thu hồi mọi phiên còn hiệu lực của user: khi phát hiện token bị dùng lại, hoặc sau khi đặt lại mật khẩu. */
	@Modifying
	@Query("update RefreshToken t set t.revokedAt = :now where t.user.id = :userId and t.revokedAt is null")
	int revokeAllActive(@Param("userId") UUID userId, @Param("now") Instant now);
}
