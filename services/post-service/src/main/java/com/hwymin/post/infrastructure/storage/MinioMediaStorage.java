package com.hwymin.post.infrastructure.storage;

import com.hwymin.post.application.exception.ServiceException;
import com.hwymin.post.config.MediaProperties;
import com.hwymin.post.domain.port.MediaStorage;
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
class MinioMediaStorage implements MediaStorage {

		private static final Logger log = LoggerFactory.getLogger(MinioMediaStorage.class);
		private static final String PUBLIC_READ_POLICY = """
				{"Version":"2012-10-17","Statement":[{"Effect":"Allow","Principal":{"AWS":["*"]},
				"Action":["s3:GetObject"],"Resource":["arn:aws:s3:::%s/*"]}]}""";

		private final MediaProperties properties;
		private final MinioClient client;
		private volatile boolean bucketReady;

		MinioMediaStorage(MediaProperties properties) {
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
				log.error("Could not store object {}", objectKey, ex);
				throw ServiceException.unavailable("media storage");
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
