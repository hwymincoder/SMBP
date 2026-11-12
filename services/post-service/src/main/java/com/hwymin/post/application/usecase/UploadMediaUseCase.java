package com.hwymin.post.application.usecase;

import com.hwymin.post.application.exception.ServiceException;
import com.hwymin.post.domain.entity.Media;
import com.hwymin.post.domain.port.MediaStorage;
import com.hwymin.post.domain.repository.MediaRepository;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.util.Arrays;
import java.util.UUID;

@Service
public class UploadMediaUseCase {

		public static final long MAX_BYTES = 10L * 1024 * 1024;

		private static final byte[] JPEG = { (byte) 0xFF, (byte) 0xD8, (byte) 0xFF };
		private static final byte[] PNG = { (byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A };
		private static final byte[] RIFF = { 'R', 'I', 'F', 'F' };
		private static final byte[] WEBP = { 'W', 'E', 'B', 'P' };

		private record ImageType(String contentType, String extension) {
		}

		private final MediaStorage storage;
		private final MediaRepository media;

		public UploadMediaUseCase(MediaStorage storage, MediaRepository media) {
			this.storage = storage;
			this.media = media;
		}

		public Media upload(UUID ownerId, byte[] content) {
			if (content.length == 0) {
				throw ServiceException.badRequest("file is empty");
			}
			if (content.length > MAX_BYTES) {
				throw new ServiceException(413, "FILE_TOO_LARGE", "file must be at most 10 MB");
			}
			ImageType type = detect(content);
			UUID id = UUID.randomUUID();
			String key = "images/" + id + "." + type.extension();
			String url = storage.store(key, new ByteArrayInputStream(content), content.length, type.contentType());
			return media.save(new Media(id, ownerId, key, url, type.contentType(), content.length));
		}

		private static ImageType detect(byte[] content) {
			if (startsWith(content, 0, JPEG)) {
				return new ImageType("image/jpeg", "jpg");
			}
			if (startsWith(content, 0, PNG)) {
				return new ImageType("image/png", "png");
			}
			if (startsWith(content, 0, RIFF) && startsWith(content, 8, WEBP)) {
				return new ImageType("image/webp", "webp");
			}
			throw new ServiceException(415, "UNSUPPORTED_MEDIA_TYPE", "only jpg, png and webp images are allowed");
		}

		private static boolean startsWith(byte[] content, int offset, byte[] signature) {
			return content.length >= offset + signature.length
					&& Arrays.equals(content, offset, offset + signature.length, signature, 0, signature.length);
		}
}
