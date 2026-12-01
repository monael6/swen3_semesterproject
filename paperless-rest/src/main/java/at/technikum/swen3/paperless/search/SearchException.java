package at.technikum.swen3.paperless.search;

/** Search-layer exception: the search index could not be queried. */
public class SearchException extends RuntimeException {
    public SearchException(String message, Throwable cause) { super(message, cause); }
}
