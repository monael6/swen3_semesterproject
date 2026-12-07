package at.technikum.swen3.indexingworker;

import java.time.Instant;

/** What is stored in Elasticsearch for each document. The search uses "content" and "fileName". */
public record IndexedDocument(Long documentId, String fileName, String content, Instant indexedAt) {
}
