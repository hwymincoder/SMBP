package com.hwymin.comment.application.usecase;

import com.hwymin.comment.application.command.MediaItem;
import com.hwymin.comment.application.exception.InvalidCommentException;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CommentInputTest {

	static final String IMAGE_URL = "https://cdn.example.com/a.png";

	@Test
	void contentIsStrippedAndRequiredWithoutMedia() {
		assertThat(CommentInput.content("  hello  ", false)).isEqualTo("hello");
		assertThatThrownBy(() -> CommentInput.content("   ", false)).isInstanceOf(InvalidCommentException.class);
		assertThatThrownBy(() -> CommentInput.content(null, false)).isInstanceOf(InvalidCommentException.class);
	}

	@Test
	void imageOnlyCommentMayHaveEmptyContent() {
		assertThat(CommentInput.content(null, true)).isEmpty();
	}

	@Test
	void contentLongerThanLimitIsRejected() {
		assertThat(CommentInput.content("a".repeat(CommentInput.MAX_CONTENT_LENGTH), false)).hasSize(2000);
		assertThatThrownBy(() -> CommentInput.content("a".repeat(CommentInput.MAX_CONTENT_LENGTH + 1), false))
				.isInstanceOf(InvalidCommentException.class);
	}

	@Test
	void mentionsAreDeduplicatedInOrder() {
		UUID a = UUID.randomUUID();
		UUID b = UUID.randomUUID();
		assertThat(CommentInput.mentions(List.of(a, b, a))).containsExactly(a, b);
		assertThat(CommentInput.mentions(null)).isEmpty();
	}

	@Test
	void mentionsRejectNullAndTooMany() {
		assertThatThrownBy(() -> CommentInput.mentions(Arrays.asList(UUID.randomUUID(), null)))
				.isInstanceOf(InvalidCommentException.class);
		List<UUID> tooMany = IntStream.rangeClosed(0, CommentInput.MAX_MENTIONS).mapToObj(i -> UUID.randomUUID()).toList();
		assertThatThrownBy(() -> CommentInput.mentions(tooMany)).isInstanceOf(InvalidCommentException.class);
	}

	@Test
	void mediaTypeDefaultsToImageAndIsNormalized() {
		UUID id = UUID.randomUUID();
		assertThat(CommentInput.media(List.of(new MediaItem(id, IMAGE_URL, null, 10, 20))))
				.containsExactly(new MediaItem(id, IMAGE_URL, "IMAGE", 10, 20));
		assertThat(CommentInput.media(List.of(new MediaItem(id, IMAGE_URL, "image", null, null))).getFirst().mediaType())
				.isEqualTo("IMAGE");
	}

	@Test
	void invalidMediaIsRejected() {
		UUID id = UUID.randomUUID();
		assertInvalid(new MediaItem(null, IMAGE_URL, "IMAGE", null, null));
		assertInvalid(new MediaItem(id, "ftp://x/a.png", "IMAGE", null, null));
		assertInvalid(new MediaItem(id, "not a url", "IMAGE", null, null));
		assertInvalid(new MediaItem(id, IMAGE_URL, "VIDEO", null, null));
		assertInvalid(new MediaItem(id, IMAGE_URL, "IMAGE", 0, 10));
		List<MediaItem> tooMany = IntStream.rangeClosed(0, CommentInput.MAX_MEDIA)
				.mapToObj(i -> new MediaItem(id, IMAGE_URL, "IMAGE", null, null)).toList();
		assertThatThrownBy(() -> CommentInput.media(tooMany)).isInstanceOf(InvalidCommentException.class);
	}

	@Test
	void sameSiteImagePathIsAccepted() {
		// Trên EC2 MINIO_PUBLIC_URL=/media nên post-service trả URL ảnh dạng /media/<bucket>/images/<id>.png
		UUID id = UUID.randomUUID();
		String path = "/media/smbp-media/images/" + id + ".png";
		assertThat(CommentInput.media(List.of(new MediaItem(id, path, "IMAGE", 640, 480))))
				.containsExactly(new MediaItem(id, path, "IMAGE", 640, 480));
	}

	@Test
	void imageUrlPointingToAnotherSiteOrRunningCodeIsRejected() {
		UUID id = UUID.randomUUID();
		assertInvalid(new MediaItem(id, "//evil.example.com/a.png", "IMAGE", null, null));
		assertInvalid(new MediaItem(id, "/\\evil.example.com/a.png", "IMAGE", null, null));
		assertInvalid(new MediaItem(id, "javascript:alert(1)", "IMAGE", null, null));
		assertInvalid(new MediaItem(id, "data:image/png;base64,iVBORw0KGgo=", "IMAGE", null, null));
		assertInvalid(new MediaItem(id, "media/smbp-media/a.png", "IMAGE", null, null));
		assertInvalid(new MediaItem(id, "/media/a b.png", "IMAGE", null, null));
		assertInvalid(new MediaItem(id, "/" + "a".repeat(CommentInput.MAX_URL_LENGTH), "IMAGE", null, null));
	}

	private static void assertInvalid(MediaItem item) {
		assertThatThrownBy(() -> CommentInput.media(List.of(item))).isInstanceOf(InvalidCommentException.class);
	}
}
