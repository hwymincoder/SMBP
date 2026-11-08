package com.hwymin.user.application.usecase;

import com.hwymin.user.application.exception.UploadException;
import com.hwymin.user.domain.entity.User;
import com.hwymin.user.domain.port.AvatarStorage;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.util.Arrays;
import java.util.UUID;

@Service
public class UploadAvatarUseCase {

	static final long MAX_BYTES = 10L * 1024 * 1024;

	private static final byte[] JPEG = { (byte) 0xFF, (byte) 0xD8, (byte) 0xFF };
	private static final byte[] PNG = { (byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A };
	private static final byte[] RIFF = { 'R', 'I', 'F', 'F' };
	private static final byte[] WEBP = { 'W', 'E', 'B', 'P' };

	private final AvatarStorage storage;
	private final UpdateProfileUseCase updateProfile;

	public UploadAvatarUseCase(AvatarStorage storage, UpdateProfileUseCase updateProfile) {
		this.storage = storage;
		this.updateProfile = updateProfile;
	}

	public User upload(UUID userId, byte[] content) {
		if (content.length == 0) {
			throw new UploadException(400, "INVALID_REQUEST", "file is empty");
		}
		if (content.length > MAX_BYTES) {
			throw new UploadException(413, "FILE_TOO_LARGE", "file must be at most 10 MB");
		}
		String[] type = detect(content);
		String key = "avatars/" + userId + "/" + UUID.randomUUID() + "." + type[1];
		String url = storage.store(key, new ByteArrayInputStream(content), content.length, type[0]);
		return updateProfile.update(userId, null, null, url);
	}

	private static String[] detect(byte[] content) {
		if (startsWith(content, 0, JPEG)) {
			return new String[] { "image/jpeg", "jpg" };
		}
		if (startsWith(content, 0, PNG)) {
			return new String[] { "image/png", "png" };
		}
		if (startsWith(content, 0, RIFF) && startsWith(content, 8, WEBP)) {
			return new String[] { "image/webp", "webp" };
		}
		throw new UploadException(415, "UNSUPPORTED_MEDIA_TYPE", "only jpg, png and webp images are allowed");
	}

	private static boolean startsWith(byte[] content, int offset, byte[] signature) {
		return content.length >= offset + signature.length
				&& Arrays.equals(content, offset, offset + signature.length, signature, 0, signature.length);
	}
}
