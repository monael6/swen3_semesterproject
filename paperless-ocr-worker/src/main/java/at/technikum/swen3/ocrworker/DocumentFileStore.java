package at.technikum.swen3.ocrworker;

import java.nio.file.Path;

/** Read access to the original document files (in production: MinIO). */
public interface DocumentFileStore {
    void download(String storageKey, Path target);
}
