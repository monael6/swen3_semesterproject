package at.technikum.swen3.indexingworker;

/** A document could not be written to Elasticsearch. */
public class IndexingException extends RuntimeException {
    public IndexingException(String message, Throwable cause) { super(message, cause); }
}
