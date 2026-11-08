package com.hwymin.user.domain.port;

import java.io.InputStream;

public interface AvatarStorage {

	String store(String objectKey, InputStream content, long size, String contentType);
}
