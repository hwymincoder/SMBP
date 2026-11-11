package com.hwymin.user.domain.repository;

import com.hwymin.user.domain.entity.User;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {

	/** Truyền email đã qua {@link User#normalizeEmail}. */
	Optional<User> findByEmail(String email);

	/**
	 * Tìm theo tên hiển thị, không phân biệt hoa/thường, chỉ người đã xác minh email và đang ACTIVE.
	 * {@code pattern} đã thoát ký tự đặc biệt của LIKE bằng '!' (xem SearchUsersUseCase).
	 * {@code excluded} (never empty, see SearchUsersUseCase) are the users who blocked the searcher: filtering them
	 * in SQL, not after the page is read, keeps every page full and the cursor correct.
	 * shortcut: LIKE '%..%' quét cả bảng, đủ cho vài chục nghìn user; nhiều hơn thì thêm index pg_trgm.
	 */
	@Query("""
			select u from User u
			where u.emailVerified = true and u.userStatus = com.hwymin.user.domain.entity.UserStatus.ACTIVE
			  and lower(u.displayName) like :pattern escape '!'
			  and u.id not in :excluded
			order by u.displayName, u.id""")
	List<User> searchByDisplayName(@Param("pattern") String pattern, @Param("excluded") Collection<UUID> excluded,
			Pageable page);

	@Query("""
			select u from User u
			where u.emailVerified = true and u.userStatus = com.hwymin.user.domain.entity.UserStatus.ACTIVE
			  and lower(u.displayName) like :pattern escape '!'
			  and u.id not in :excluded
			  and (u.displayName > :afterName or (u.displayName = :afterName and u.id > :afterId))
			order by u.displayName, u.id""")
	List<User> searchByDisplayNameAfter(@Param("pattern") String pattern, @Param("excluded") Collection<UUID> excluded,
			@Param("afterName") String afterName, @Param("afterId") UUID afterId, Pageable page);
}
