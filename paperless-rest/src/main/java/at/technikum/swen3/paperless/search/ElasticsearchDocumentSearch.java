package at.technikum.swen3.paperless.search;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.elasticsearch.core.search.Hit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Searches the "content" (OCR text) and "fileName" fields. Fuzziness AUTO also finds words
 * with small typos, e.g. "Helo" finds "Hello".
 */
@Component
public class ElasticsearchDocumentSearch implements DocumentSearch {
    private static final Logger log = LoggerFactory.getLogger(ElasticsearchDocumentSearch.class);
    private static final int MAX_RESULTS = 50;
    private final ElasticsearchClient client;
    private final String indexName;

    public ElasticsearchDocumentSearch(ElasticsearchClient client,
                                       @Value("${paperless.elasticsearch.index}") String indexName) {
        this.client = client;
        this.indexName = indexName;
    }

    @Override
    public List<Long> findDocumentIds(String query) {
        try {
            SearchResponse<Void> response = client.search(search -> search
                    .index(indexName)
                    // No error before the first document has been indexed (index does not exist yet)
                    .ignoreUnavailable(true)
                    .size(MAX_RESULTS)
                    .source(source -> source.fetch(false))
                    .query(q -> q.multiMatch(match -> match
                            .query(query)
                            .fields("content", "fileName")
                            .fuzziness("AUTO"))), Void.class);
            List<Long> ids = response.hits().hits().stream().map(Hit::id).map(Long::valueOf).toList();
            log.info("Search for '{}' found {} document(s)", query, ids.size());
            return ids;
        } catch (Exception exception) {
            log.error("Search for '{}' failed", query, exception);
            throw new SearchException("Search is not available", exception);
        }
    }
}
