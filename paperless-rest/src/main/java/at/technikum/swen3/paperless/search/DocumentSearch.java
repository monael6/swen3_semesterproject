package at.technikum.swen3.paperless.search;

import java.util.List;

/** Full-text search over the recognized text of the documents. */
public interface DocumentSearch {
    /** Returns the ids of matching documents, best match first. */
    List<Long> findDocumentIds(String query);
}
