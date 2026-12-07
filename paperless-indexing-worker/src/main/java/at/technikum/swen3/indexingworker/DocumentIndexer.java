package at.technikum.swen3.indexingworker;

/** Writes documents into the full-text search index. */
public interface DocumentIndexer {
    void index(IndexedDocument document);
}
