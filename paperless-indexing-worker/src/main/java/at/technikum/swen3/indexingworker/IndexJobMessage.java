package at.technikum.swen3.indexingworker;

import java.time.Instant;

/** Message received from the OCR worker: the recognized text of one document (same JSON fields). */
public record IndexJobMessage(Long documentId, String fileName, String content, Instant processedAt) {
}
