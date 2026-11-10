package com.hwymin.user.infrastructure.storage;

import com.hwymin.user.application.exception.UploadException;
import com.hwymin.user.config.MediaProperties;
import com.hwymin.user.domain.port.AvatarStorage;
import io.minio.BucketExistsArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.SetBucketPolicyArgs;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.InputStream;

@Component
class MinioAvatarStorage implements AvatarStorage {

	private static final Logger log = LoggerFactory.getLogger(MinioAvatarStorage.class);
	private static final String PUBLIC_READ_POLICY = """
			{"Version":"2012-10-17","Statement":[{"Effect":"Allow","Principal":{"AWS":["*"]},
			"Action":["s3:GetObject"],"Resource":["arn:aws:s3:::%s/*"]}]}""";

	private final MediaProperties properties;
	private final MinioClient client;
	private volatile boolean bucketReady;

	MinioAvatarStorage(MediaProperties properties) {
		this.properties = properties;
		this.client = MinioClient.builder().endpoint(properties.endpoint())
				.credentials(properties.accessKey(), properties.secretKey()).build();
	}

	@Override
	public String store(String objectKey, InputStream content, long size, String contentType) {
		try {
			ensureBucket();
			client.putObject(PutObjectArgs.builder().bucket(properties.bucket()).object(objectKey)
					.stream(content, size, -1).contentType(contentType).build());
			return properties.publicUrl() + "/" + properties.bucket() + "/" + objectKey;
		}
		catch (Exception ex) {
			log.error("Could not store avatar {}", objectKey, ex);
			throw new UploadException(503, "STORAGE_UNAVAILABLE", "media storage is unavailable");
		}
	}

	private void ensureBucket() throws Exception {
		if (bucketReady) {
			return;
		}
		String bucket = properties.bucket();
		if (!client.bucketExists(BucketExistsArgs.builder().bucket(bucket).build())) {
			client.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
		}
		client.setBucketPolicy(SetBucketPolicyArgs.builder().bucket(bucket)
				.config(PUBLIC_READ_POLICY.formatted(bucket)).build());
		bucketReady = true;
	}
}
