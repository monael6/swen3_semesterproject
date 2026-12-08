package at.technikum.swen3.paperless.storage;

import io.minio.BucketExistsArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.ByteArrayInputStream;
import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MinioDocumentStorageTest {
    @Mock MinioClient minioClient;
    private MinioDocumentStorage storage;

    @BeforeEach
    void setUp() {
        storage = new MinioDocumentStorage(minioClient,
                new MinioProperties("http://minio:9000", "user", "secret", "documents"));
    }

    private static ByteArrayInputStream content() {
        return new ByteArrayInputStream("%PDF-1.4".getBytes());
    }

    @Test
    void storeCreatesMissingBucketAndUploadsFile() throws Exception {
        when(minioClient.bucketExists(any(BucketExistsArgs.class))).thenReturn(false);

        storage.store("abc.pdf", content(), 8, "application/pdf");

        verify(minioClient).makeBucket(any(MakeBucketArgs.class));
        ArgumentCaptor<PutObjectArgs> args = ArgumentCaptor.forClass(PutObjectArgs.class);
        verify(minioClient).putObject(args.capture());
        assertEquals("documents", args.getValue().bucket());
        assertEquals("abc.pdf", args.getValue().object());
        assertEquals("application/pdf", args.getValue().contentType());
    }

    @Test
    void storeChecksBucketOnlyOnce() throws Exception {
        when(minioClient.bucketExists(any(BucketExistsArgs.class))).thenReturn(true);

        storage.store("one.pdf", content(), 8, "application/pdf");
        storage.store("two.pdf", content(), 8, "application/pdf");

        verify(minioClient, times(1)).bucketExists(any(BucketExistsArgs.class));
        verify(minioClient, never()).makeBucket(any(MakeBucketArgs.class));
        verify(minioClient, times(2)).putObject(any(PutObjectArgs.class));
    }

    @Test
    void storeWrapsMinioErrorsInStorageException() throws Exception {
        when(minioClient.bucketExists(any(BucketExistsArgs.class))).thenThrow(new IOException("refused"));

        assertThrows(StorageException.class, () -> storage.store("abc.pdf", content(), 8, "application/pdf"));
    }

    @Test
    void deleteRemovesObject() throws Exception {
        storage.delete("abc.pdf");

        ArgumentCaptor<RemoveObjectArgs> args = ArgumentCaptor.forClass(RemoveObjectArgs.class);
        verify(minioClient).removeObject(args.capture());
        assertEquals("abc.pdf", args.getValue().object());
    }

    @Test
    void deleteWrapsMinioErrorsInStorageException() throws Exception {
        doThrow(new IOException("refused")).when(minioClient).removeObject(any(RemoveObjectArgs.class));

        assertThrows(StorageException.class, () -> storage.delete("abc.pdf"));
    }
}
