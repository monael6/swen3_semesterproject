package at.technikum.swen3.ocrworker;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class OcrJobListenerTest {
    private final OcrProcessor processor = mock(OcrProcessor.class);
    private final OcrJobListener listener = new OcrJobListener(processor);

    private static OcrJobMessage job(Long documentId, String storageKey) {
        return new OcrJobMessage(documentId, "invoice.pdf", "application/pdf", 42L, Instant.now(), storageKey);
    }

    @Test
    void passesValidJobToProcessor() {
        OcrJobMessage job = job(1L, "abc.pdf");
        listener.onMessage(job);
        verify(processor).process(job);
    }

    @Test
    void rejectsJobWithoutDocumentId() {
        assertThrows(InvalidOcrJobException.class, () -> listener.onMessage(job(null, "abc.pdf")));
        verifyNoInteractions(processor);
    }

    @Test
    void rejectsJobWithoutStorageKey() {
        assertThrows(InvalidOcrJobException.class, () -> listener.onMessage(job(1L, null)));
        verifyNoInteractions(processor);
    }
}
