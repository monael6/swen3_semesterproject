package at.technikum.swen3.ocrworker;

/** Performs OCR for one document. */
public interface OcrProcessor {
    void process(OcrJobMessage job);
}
