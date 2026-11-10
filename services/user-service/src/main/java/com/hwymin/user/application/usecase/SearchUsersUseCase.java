package com.hwymin.user.application.usecase;

import com.hwymin.user.domain.entity.User;
import com.hwymin.user.domain.repository.UserRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class SearchUsersUseCase {

	public record SearchPage(List<User> items, String nextCursor) {
	}

	private final UserRepository users;

	public SearchUsersUseCase(UserRepository users) {
		this.users = users;
	}

	@Transactional(readOnly = true)
	public SearchPage search(String query, String cursor, int limit) {
		String escaped = query.trim().toLowerCase(Locale.ROOT).replace("!", "!!").replace("%", "!%").replace("_", "!_");
		String pattern = "%" + escaped + "%";
		PageRequest page = PageRequest.of(0, limit + 1);
		List<User> rows;
		if (cursor == null) {
			rows = users.searchByDisplayName(pattern, page);
		}
		else {
			String raw = decode(cursor);
			int separator = raw.lastIndexOf('|');
			rows = users.searchByDisplayNameAfter(pattern, raw.substring(0, separator),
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
