package at.technikum.swen3.ocrworker;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Comparator;
import java.util.stream.Stream;

/** Full OCR flow for one job: load the PDF from MinIO, recognize the text, send it on for indexing. */
@Service
public class DocumentOcrProcessor implements OcrProcessor {
    private static final Logger log = LoggerFactory.getLogger(DocumentOcrProcessor.class);
    private final DocumentFileStore fileStore;
    private final TextRecognizer textRecognizer;
    private final OcrResultPublisher resultPublisher;

    public DocumentOcrProcessor(DocumentFileStore fileStore, TextRecognizer textRecognizer,
                                OcrResultPublisher resultPublisher) {
        this.fileStore = fileStore;
        this.textRecognizer = textRecognizer;
        this.resultPublisher = resultPublisher;
    }

    @Override
    public void process(OcrJobMessage job) {
        Path workDir = createWorkDir(job.documentId());
        try {
            Path pdf = workDir.resolve("document.pdf");
            fileStore.download(job.storageKey(), pdf);

            long start = System.currentTimeMillis();
            String text = textRecognizer.recognize(pdf);
            log.info("OCR finished for document id={} in {} ms ({} characters)",
                    job.documentId(), System.currentTimeMillis() - start, text.length());

            resultPublisher.publish(new IndexJobMessage(job.documentId(), job.fileName(), text, Instant.now()));
        } finally {
            deleteQuietly(workDir);
        }
    }

    private Path createWorkDir(Long documentId) {
        try {
            return Files.createTempDirectory("ocr-" + documentId + "-");
        } catch (IOException exception) {
            throw new OcrException("Could not create a temporary directory", exception);
        }
    }

    private void deleteQuietly(Path dir) {
        try (Stream<Path> files = Files.walk(dir)) {
            files.sorted(Comparator.reverseOrder()).forEach(file -> file.toFile().delete());
        } catch (IOException exception) {
            log.warn("Could not delete temporary directory {}", dir);
        }
    }
}
