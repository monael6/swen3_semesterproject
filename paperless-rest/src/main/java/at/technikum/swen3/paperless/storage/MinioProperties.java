package at.technikum.swen3.paperless.storage;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Connection settings for MinIO, read from the "minio.*" entries in application.properties. */
@ConfigurationProperties(prefix = "minio")
public record MinioProperties(String endpoint, String accessKey, String secretKey, String bucket) {
}
