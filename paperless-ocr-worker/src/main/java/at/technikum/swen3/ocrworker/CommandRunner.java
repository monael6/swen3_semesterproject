package at.technikum.swen3.ocrworker;

import java.util.List;

/** Runs an external program (Ghostscript, Tesseract) and returns what it printed. */
public interface CommandRunner {
    String run(List<String> command);
}
