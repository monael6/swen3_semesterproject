package at.technikum.swen3.indexingworker;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class IndexJobListenerTest {
    private final DocumentIndexer indexer = mock(DocumentIndexer.class);
    private final IndexJobListener listener = new IndexJobListener(indexer);

    @Test
    void indexesTextOfDocument() {
        listener.onMessage(new IndexJobMessage(7L, "hello.pdf", "Hello World", Instant.now()));

        ArgumentCaptor<IndexedDocument> document = ArgumentCaptor.forClass(IndexedDocument.class);
        verify(indexer).index(document.capture());
        assertEquals(7L, document.getValue().documentId());
        assertEquals("hello.pdf", document.getValue().fileName());
        assertEquals("Hello World", document.getValue().content());
        assertNotNull(document.getValue().indexedAt());
    }

    @Test
    void indexesDocumentWithoutTextAsEmptyContent() {
        listener.onMessage(new IndexJobMessage(7L, "scan.pdf", null, Instant.now()));

        ArgumentCaptor<IndexedDocument> document = ArgumentCaptor.forClass(IndexedDocument.class);
        verify(indexer).index(document.capture());
        assertEquals("", document.getValue().content());
    }

    @Test
    void rejectsJobWithoutDocumentId() {
        assertThrows(InvalidIndexJobException.class,
                () -> listener.onMessage(new IndexJobMessage(null, "hello.pdf", "text", Instant.now())));
        verifyNoInteractions(indexer);
    }
}
