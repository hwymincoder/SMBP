package com.hwymin.post.domain.port;

import java.io.InputStream;

public interface MediaStorage {

		String store(String objectKey, InputStream content, long size, String contentType);
}
