package at.technikum.swen3.indexingworker;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch.core.IndexResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Stores each document under its database id. Indexing the same document again
 * overwrites the old entry, so a repeated message does not create duplicates.
 */
@Component
public class ElasticsearchDocumentIndexer implements DocumentIndexer {
    private static final Logger log = LoggerFactory.getLogger(ElasticsearchDocumentIndexer.class);
    private final ElasticsearchClient client;
    private final String indexName;

    public ElasticsearchDocumentIndexer(ElasticsearchClient client,
                                        @Value("${paperless.elasticsearch.index}") String indexName) {
        this.client = client;
        this.indexName = indexName;
    }

    @Override
    public void index(IndexedDocument document) {
        try {
            IndexResponse response = client.index(request -> request
                    .index(indexName)
                    .id(String.valueOf(document.documentId()))
                    .document(document));
            log.info("Indexed document id={} in '{}' (result: {})",
                    document.documentId(), indexName, response.result());
        } catch (Exception exception) {
            log.error("Could not index document id={} in '{}'", document.documentId(), indexName, exception);
            throw new IndexingException("Elasticsearch is not available", exception);
        }
    }
}
