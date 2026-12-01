package at.technikum.swen3.ocrworker;

import java.time.Instant;

/** Sent to the indexing worker after OCR: the recognized text of one document. */
public record IndexJobMessage(Long documentId, String fileName, String content, Instant processedAt) {
}
