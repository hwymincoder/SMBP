package com.hwymin.user.application.usecase;

import com.hwymin.user.domain.entity.User;
import com.hwymin.user.domain.port.BlockDirectory;
import com.hwymin.user.domain.repository.UserRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class SearchUsersUseCase {

	public record SearchPage(List<User> items, String nextCursor) {
	}

	/** Stands in for "nobody" so the SQL is always {@code not in (...)} with at least one value. */
	private static final UUID NOBODY = new UUID(0L, 0L);

	private final UserRepository users;
	private final BlockDirectory blocks;

	public SearchUsersUseCase(UserRepository users, BlockDirectory blocks) {
		this.users = users;
		this.blocks = blocks;
	}

	/**
	 * Người đã chặn {@code viewerId} không bao giờ xuất hiện trong kết quả (lọc ngay trong SQL nên trang nào cũng đủ và
	 * cursor vẫn đúng). Không có @Transactional: lời gọi friend-service không được giữ kết nối DB trong lúc chờ.
	 */
	public SearchPage search(UUID viewerId, String query, String cursor, int limit) {
		String escaped = query.trim().toLowerCase(Locale.ROOT).replace("!", "!!").replace("%", "!%").replace("_", "!_");
		String pattern = "%" + escaped + "%";
		Set<UUID> blockers = blocks.blockersOf(viewerId);
		Collection<UUID> excluded = blockers.isEmpty() ? Set.of(NOBODY) : blockers;
		PageRequest page = PageRequest.of(0, limit + 1);
		List<User> rows;
		if (cursor == null) {
			rows = users.searchByDisplayName(pattern, excluded, page);
		}
		else {
			String raw = decode(cursor);
			int separator = raw.lastIndexOf('|');
			rows = users.searchByDisplayNameAfter(pattern, excluded, raw.substring(0, separator),
					UUID.fromString(raw.substring(separator + 1)), page);
		}
		boolean hasMore = rows.size() > limit;
		List<User> items = hasMore ? rows.subList(0, limit) : rows;
		String next = null;
		if (hasMore) {
			User last = items.getLast();
			next = Base64.getUrlEncoder().withoutPadding()
					.encodeToString((last.getDisplayName() + "|" + last.getId()).getBytes(StandardCharsets.UTF_8));
		}
		return new SearchPage(items, next);
	}

	private static String decode(String cursor) {
		try {
			return new String(Base64.getUrlDecoder().decode(cursor), StandardCharsets.UTF_8);
		}
		catch (IllegalArgumentException ex) {
			throw new com.hwymin.user.application.exception.UploadException(400, "INVALID_CURSOR", "cursor is invalid");
		}
	}
}
