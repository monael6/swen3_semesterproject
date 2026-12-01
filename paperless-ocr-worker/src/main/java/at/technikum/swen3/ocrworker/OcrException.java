package at.technikum.swen3.ocrworker;

/** Text recognition failed (Ghostscript or Tesseract returned an error). */
public class OcrException extends RuntimeException {
    public OcrException(String message, Throwable cause) { super(message, cause); }
}
