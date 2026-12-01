package at.technikum.swen3.indexingworker;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.Result;
import co.elastic.clients.elasticsearch.core.IndexRequest;
import co.elastic.clients.elasticsearch.core.IndexResponse;
import co.elastic.clients.util.ObjectBuilder;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.io.IOException;
import java.time.Instant;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ElasticsearchDocumentIndexerTest {
    private final ElasticsearchClient client = mock(ElasticsearchClient.class);
    private final ElasticsearchDocumentIndexer indexer = new ElasticsearchDocumentIndexer(client, "documents");
    private final IndexedDocument document = new IndexedDocument(7L, "hello.pdf", "Hello World", Instant.now());

    @Test
    @SuppressWarnings("unchecked")
    void storesDocumentUnderItsIdInConfiguredIndex() throws IOException {
        when(client.index(any(Function.class))).thenReturn(IndexResponse.of(response -> response
                .index("documents").id("7").result(Result.Created).version(1L)
                .primaryTerm(1L).seqNo(0L)
                .shards(shards -> shards.total(1).successful(1).failed(0))));

        indexer.index(document);

        ArgumentCaptor<Function<IndexRequest.Builder<IndexedDocument>, ObjectBuilder<IndexRequest<IndexedDocument>>>>
                builder = ArgumentCaptor.forClass(Function.class);
        verify(client).index(builder.capture());
        IndexRequest<IndexedDocument> request = builder.getValue().apply(new IndexRequest.Builder<>()).build();
        assertEquals("documents", request.index());
        assertEquals("7", request.id());
        assertEquals(document, request.document());
    }

    @Test
    @SuppressWarnings("unchecked")
    void wrapsClientErrorsInIndexingException() throws IOException {
        when(client.index(any(Function.class))).thenThrow(new IOException("connection refused"));

        assertThrows(IndexingException.class, () -> indexer.index(document));
    }
}
