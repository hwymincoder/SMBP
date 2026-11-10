package com.hwymin.feed.domain.ranking;

import java.text.Normalizer;
import java.util.List;
import java.util.regex.Pattern;

public final class EngagementBait {

	private static final List<Pattern> PATTERNS = List.of(
			Pattern.compile("\\b(like|thich|tha tim|tha like)\\s+(neu|de|ngay|khi)\\b"),
			Pattern.compile("\\b(share|chia se)\\s+(neu|de|ngay|cho)\\b"),
			Pattern.compile("\\b(comment|cmt|binh luan|go)\\s+['\"“”]?(co|yes|1|amen|ok)['\"“”]?(\\s|$|[.!])"),
			Pattern.compile("\\btag\\s+(\\d+\\s+)?(nguoi|ban|dua|thang|con)\\b"),
			Pattern.compile("\\b(like|share|comment)\\s+(for|if|to)\\b"),
			Pattern.compile("\\bvote\\s+(bang|by)\\s+(like|reaction|cam xuc)\\b"));

	private EngagementBait() {
	}

	public static boolean detect(String content) {
		if (content == null || content.isBlank()) {
			return false;
		}
		String text = normalize(content);
		return PATTERNS.stream().anyMatch(p -> p.matcher(text).find());
	}

	static String normalize(String content) {
		String decomposed = Normalizer.normalize(content.toLowerCase().replace('đ', 'd'), Normalizer.Form.NFD);
		return decomposed.replaceAll("\\p{M}+", "").replaceAll("\\s+", " ");
	}
}
