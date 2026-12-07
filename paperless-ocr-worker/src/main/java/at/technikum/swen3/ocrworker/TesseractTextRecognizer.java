package at.technikum.swen3.ocrworker;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

/**
 * OCR in two steps, because Tesseract cannot read PDFs directly:
 * 1. Ghostscript renders every PDF page into a PNG image (300 dpi, grayscale).
 * 2. Tesseract reads the text from each image.
 */
@Component
public class TesseractTextRecognizer implements TextRecognizer {
    private static final Logger log = LoggerFactory.getLogger(TesseractTextRecognizer.class);
    private final CommandRunner commandRunner;
    private final String languages;

    public TesseractTextRecognizer(CommandRunner commandRunner,
                                   @Value("${paperless.ocr.languages}") String languages) {
        this.commandRunner = commandRunner;
        this.languages = languages;
    }

    @Override
    public String recognize(Path pdf) {
        Path pagesDir = pdf.resolveSibling("pages");
        try {
            Files.createDirectories(pagesDir);
            commandRunner.run(List.of("gs", "-q", "-dNOPAUSE", "-dBATCH", "-dSAFER",
                    "-sDEVICE=pnggray", "-r300",
                    "-sOutputFile=" + pagesDir.resolve("page-%03d.png"), pdf.toString()));

            List<Path> pages = listPages(pagesDir);
            log.info("Rendered {} page(s) of {}", pages.size(), pdf.getFileName());
            StringBuilder text = new StringBuilder();
            for (Path page : pages) {
                text.append(commandRunner.run(List.of("tesseract", page.toString(), "stdout", "-l", languages)))
                        .append('\n');
            }
            return text.toString().strip();
        } catch (IOException exception) {
            throw new OcrException("Could not prepare pages for OCR", exception);
        }
    }

    private List<Path> listPages(Path pagesDir) throws IOException {
        try (Stream<Path> files = Files.list(pagesDir)) {
            return files.filter(file -> file.getFileName().toString().endsWith(".png")).sorted().toList();
        }
    }
}
