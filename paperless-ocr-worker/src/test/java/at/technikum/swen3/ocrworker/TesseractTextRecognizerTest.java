package at.technikum.swen3.ocrworker;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

class TesseractTextRecognizerTest {
    @TempDir Path tempDir;
    private final CommandRunner commandRunner = mock(CommandRunner.class);
    private final TesseractTextRecognizer recognizer = new TesseractTextRecognizer(commandRunner, "deu+eng");

    /** Simulates Ghostscript: creates the page images in the output directory. */
    private void ghostscriptCreates(String... pageNames) {
        when(commandRunner.run(argThat(command -> command != null && command.getFirst().equals("gs"))))
                .thenAnswer(call -> {
                    for (String name : pageNames) {
                        Files.createFile(tempDir.resolve("pages").resolve(name));
                    }
                    return "";
                });
    }

    @Test
    void readsEveryPageInOrderAndJoinsText() {
        ghostscriptCreates("page-002.png", "page-001.png");
        when(commandRunner.run(List.of("tesseract", tempDir.resolve("pages/page-001.png").toString(),
                "stdout", "-l", "deu+eng"))).thenReturn("Hello\n");
        when(commandRunner.run(List.of("tesseract", tempDir.resolve("pages/page-002.png").toString(),
                "stdout", "-l", "deu+eng"))).thenReturn("World\n");

        String text = recognizer.recognize(tempDir.resolve("document.pdf"));

        assertEquals("Hello\n\nWorld", text);
    }

    @Test
    void returnsEmptyTextForDocumentWithoutPages() {
        ghostscriptCreates();

        assertEquals("", recognizer.recognize(tempDir.resolve("document.pdf")));
        verify(commandRunner, never()).run(argThat(command -> command.getFirst().equals("tesseract")));
    }

    @Test
    void passesOcrErrorsOn() {
        when(commandRunner.run(argThat(command -> command.getFirst().equals("gs"))))
                .thenThrow(new OcrException("gs failed", null));

        assertThrows(OcrException.class, () -> recognizer.recognize(tempDir.resolve("document.pdf")));
    }

    /** Real OCR with the installed programs. Only runs where Ghostscript and Tesseract exist (Docker image). */
    @Test
    void recognizesTextOfRealPdf() throws IOException {
        org.junit.jupiter.api.Assumptions.assumeTrue(isInstalled("gs") && isInstalled("tesseract"),
                "Ghostscript or Tesseract not installed");
        Path pdf = tempDir.resolve("hello.pdf");
        Files.copy(getClass().getResourceAsStream("/HelloWorld.pdf"), pdf);

        String text = new TesseractTextRecognizer(new ProcessCommandRunner(), "eng").recognize(pdf);

        assertTrue(text.contains("Hello World"), "OCR result was: " + text);
    }

    private static boolean isInstalled(String program) {
        try {
            return new ProcessBuilder(program, "--version").start().waitFor() == 0;
        } catch (Exception exception) {
            return false;
        }
    }
}
