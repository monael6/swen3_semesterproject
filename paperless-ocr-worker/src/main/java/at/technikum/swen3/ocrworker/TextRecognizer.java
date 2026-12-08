package at.technikum.swen3.ocrworker;

import java.nio.file.Path;

/** Turns a PDF file into plain text. */
public interface TextRecognizer {
    String recognize(Path pdf);
}
