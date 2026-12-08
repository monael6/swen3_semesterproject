package at.technikum.swen3.ocrworker;

import io.minio.GetObjectArgs;
import io.minio.MinioClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Downloads the original PDF that the REST server stored in MinIO. */
@Component
public class MinioDocumentFileStore implements DocumentFileStore {
    private static final Logger log = LoggerFactory.getLogger(MinioDocumentFileStore.class);
    private final MinioClient minioClient;
    private final String bucket;

    public MinioDocumentFileStore(MinioClient minioClient, MinioProperties properties) {
        this.minioClient = minioClient;
        this.bucket = properties.bucket();
    }

    @Override
    public void download(String storageKey, Path target) {
        try (InputStream content = minioClient.getObject(
                GetObjectArgs.builder().bucket(bucket).object(storageKey).build())) {
            long size = Files.copy(content, target, StandardCopyOption.REPLACE_EXISTING);
            log.info("Downloaded '{}' from bucket '{}' ({} bytes)", storageKey, bucket, size);
        } catch (Exception exception) {
            log.error("Could not download '{}' from bucket '{}'", storageKey, bucket, exception);
            throw new StorageException("Document file could not be loaded from storage", exception);
        }
    }
}
