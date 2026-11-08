package com.hwymin.user.domain.repository;

import com.hwymin.user.domain.entity.User;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {

	/** Truyền email đã qua {@link User#normalizeEmail}. */
	Optional<User> findByEmail(String email);

	/**
	 * Tìm theo tên hiển thị, không phân biệt hoa/thường, chỉ người đã xác minh email và đang ACTIVE.
	 * {@code pattern} đã thoát ký tự đặc biệt của LIKE bằng '!' (xem SearchUsersUseCase).
	 * shortcut: LIKE '%..%' quét cả bảng, đủ cho vài chục nghìn user; nhiều hơn thì thêm index pg_trgm.
	 */
	@Query("""
			select u from User u
			where u.emailVerified = true and u.userStatus = com.hwymin.user.domain.entity.UserStatus.ACTIVE
			  and lower(u.displayName) like :pattern escape '!'
			order by u.displayName, u.id""")
	List<User> searchByDisplayName(@Param("pattern") String pattern, Pageable page);

	@Query("""
			select u from User u
			where u.emailVerified = true and u.userStatus = com.hwymin.user.domain.entity.UserStatus.ACTIVE
			  and lower(u.displayName) like :pattern escape '!'
			  and (u.displayName > :afterName or (u.displayName = :afterName and u.id > :afterId))
			order by u.displayName, u.id""")
	List<User> searchByDisplayNameAfter(@Param("pattern") String pattern, @Param("afterName") String afterName,
			@Param("afterId") UUID afterId, Pageable page);
}
