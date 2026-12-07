package at.technikum.swen3.paperless.search;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch.core.SearchRequest;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.elasticsearch.core.search.Hit;
import co.elastic.clients.util.ObjectBuilder;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.io.IOException;
import java.util.List;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class ElasticsearchDocumentSearchTest {
    private final ElasticsearchClient client = mock(ElasticsearchClient.class);
    private final ElasticsearchDocumentSearch search = new ElasticsearchDocumentSearch(client, "documents");

    private static SearchResponse<Void> responseWithIds(String... ids) {
        return SearchResponse.of(response -> response
                .took(1).timedOut(false)
                .shards(shards -> shards.total(1).successful(1).failed(0))
                .hits(hits -> hits.hits(java.util.Arrays.stream(ids)
                        .map(id -> Hit.<Void>of(hit -> hit.index("documents").id(id))).toList())));
    }

    @Test
    @SuppressWarnings("unchecked")
    void returnsIdsOfHitsInOrder() throws IOException {
        when(client.search(any(Function.class), eq(Void.class))).thenReturn(responseWithIds("2", "1"));

        assertEquals(List.of(2L, 1L), search.findDocumentIds("hello"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void runsFuzzyQueryOnContentAndFileName() throws IOException {
        when(client.search(any(Function.class), eq(Void.class))).thenReturn(responseWithIds());

        search.findDocumentIds("hello");

        ArgumentCaptor<Function<SearchRequest.Builder, ObjectBuilder<SearchRequest>>> builder =
                ArgumentCaptor.forClass(Function.class);
        verify(client).search(builder.capture(), eq(Void.class));
        SearchRequest request = builder.getValue().apply(new SearchRequest.Builder()).build();
        assertEquals(List.of("documents"), request.index());
        assertEquals("hello", request.query().multiMatch().query());
        assertEquals(List.of("content", "fileName"), request.query().multiMatch().fields());
        assertEquals("AUTO", request.query().multiMatch().fuzziness());
    }

    @Test
    @SuppressWarnings("unchecked")
    void wrapsClientErrorsInSearchException() throws IOException {
        when(client.search(any(Function.class), eq(Void.class))).thenThrow(new IOException("connection refused"));

        assertThrows(SearchException.class, () -> search.findDocumentIds("hello"));
    }
}
