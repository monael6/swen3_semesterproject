package at.technikum.swen3.ocrworker;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DocumentOcrProcessorTest {
    @Mock DocumentFileStore fileStore;
    @Mock TextRecognizer textRecognizer;
    @Mock OcrResultPublisher resultPublisher;
    @InjectMocks DocumentOcrProcessor processor;

    private final OcrJobMessage job =
            new OcrJobMessage(7L, "hello.pdf", "application/pdf", 42L, Instant.now(), "abc.pdf");

    @Test
    void downloadsRecognizesAndPublishesText() {
        when(textRecognizer.recognize(any())).thenReturn("Hello World");

        processor.process(job);

        verify(fileStore).download(eq("abc.pdf"), any(Path.class));
        ArgumentCaptor<IndexJobMessage> result = ArgumentCaptor.forClass(IndexJobMessage.class);
        verify(resultPublisher).publish(result.capture());
        assertEquals(7L, result.getValue().documentId());
        assertEquals("hello.pdf", result.getValue().fileName());
        assertEquals("Hello World", result.getValue().content());
    }

    @Test
    void recognizesTheFileThatWasDownloadedAndDeletesItAfterwards() {
        ArgumentCaptor<Path> downloaded = ArgumentCaptor.forClass(Path.class);
        when(textRecognizer.recognize(any())).thenReturn("text");

        processor.process(job);

        verify(fileStore).download(eq("abc.pdf"), downloaded.capture());
        verify(textRecognizer).recognize(downloaded.getValue());
        assertFalse(Files.exists(downloaded.getValue().getParent()));
    }

    @Test
    void doesNotPublishWhenStorageFails() {
        doThrow(new StorageException("down", null)).when(fileStore).download(any(), any());

        assertThrows(StorageException.class, () -> processor.process(job));
        verifyNoInteractions(textRecognizer, resultPublisher);
    }

    @Test
    void doesNotPublishWhenOcrFails() {
        when(textRecognizer.recognize(any())).thenThrow(new OcrException("tesseract failed", null));

        assertThrows(OcrException.class, () -> processor.process(job));
        verifyNoInteractions(resultPublisher);
    }
}
