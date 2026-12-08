package at.technikum.swen3.paperless.storage;

import io.minio.BucketExistsArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.InputStream;

/** Saves document files as objects in one MinIO bucket. The bucket is created on first use. */
@Component
public class MinioDocumentStorage implements DocumentStorage {
    private static final Logger log = LoggerFactory.getLogger(MinioDocumentStorage.class);
    private final MinioClient minioClient;
    private final String bucket;
    private volatile boolean bucketReady;

    public MinioDocumentStorage(MinioClient minioClient, MinioProperties properties) {
        this.minioClient = minioClient;
        this.bucket = properties.bucket();
    }

    @Override
    public void store(String objectKey, InputStream content, long size, String contentType) {
        try {
            ensureBucketExists();
            minioClient.putObject(PutObjectArgs.builder()
                    .bucket(bucket)
                    .object(objectKey)
                    .stream(content, size, -1)
                    .contentType(contentType)
                    .build());
            log.info("Stored object '{}' in bucket '{}' ({} bytes)", objectKey, bucket, size);
        } catch (Exception exception) {
            log.error("Could not store object '{}' in bucket '{}'", objectKey, bucket, exception);
            throw new StorageException("File storage is not available", exception);
        }
    }

    @Override
    public void delete(String objectKey) {
        try {
            minioClient.removeObject(RemoveObjectArgs.builder().bucket(bucket).object(objectKey).build());
            log.info("Deleted object '{}' from bucket '{}'", objectKey, bucket);
        } catch (Exception exception) {
            log.error("Could not delete object '{}' from bucket '{}'", objectKey, bucket, exception);
            throw new StorageException("File could not be deleted from storage", exception);
        }
    }

    // Lazy instead of at startup: MinIO may still be booting when the REST server starts.
    private void ensureBucketExists() throws Exception {
        if (bucketReady) {
            return;
        }
        if (!minioClient.bucketExists(BucketExistsArgs.builder().bucket(bucket).build())) {
            minioClient.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
            log.info("Created bucket '{}'", bucket);
        }
        bucketReady = true;
    }
}
