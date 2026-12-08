package at.technikum.swen3.paperless.storage;

import java.io.InputStream;

/** Stores the original files of uploaded documents (in production: MinIO). */
public interface DocumentStorage {
    void store(String objectKey, InputStream content, long size, String contentType);

    void delete(String objectKey);
}
