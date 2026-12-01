package at.technikum.swen3.ocrworker;

import io.minio.GetObjectArgs;
import io.minio.GetObjectResponse;
import io.minio.MinioClient;
import okhttp3.Headers;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class MinioDocumentFileStoreTest {
    @TempDir Path tempDir;
    private final MinioClient minioClient = mock(MinioClient.class);
    private final MinioDocumentFileStore fileStore = new MinioDocumentFileStore(minioClient,
            new MinioProperties("http://minio:9000", "user", "secret", "documents"));

    @Test
    void writesObjectContentToTargetFile() throws Exception {
        when(minioClient.getObject(any(GetObjectArgs.class))).thenReturn(new GetObjectResponse(
                Headers.of(), "documents", null, "abc.pdf", new ByteArrayInputStream("%PDF-1.4".getBytes())));
        Path target = tempDir.resolve("document.pdf");

        fileStore.download("abc.pdf", target);

        assertEquals("%PDF-1.4", Files.readString(target));
    }

    @Test
    void wrapsMinioErrorsInStorageException() throws Exception {
        when(minioClient.getObject(any(GetObjectArgs.class))).thenThrow(new IOException("refused"));

        assertThrows(StorageException.class, () -> fileStore.download("abc.pdf", tempDir.resolve("x.pdf")));
    }
}
