package at.technikum.swen3.paperless.document;

import at.technikum.swen3.paperless.category.Category;
import at.technikum.swen3.paperless.category.CategoryRepository;
import at.technikum.swen3.paperless.messaging.OcrJobMessage;
import at.technikum.swen3.paperless.messaging.OcrJobPublisher;
import at.technikum.swen3.paperless.search.DocumentSearch;
import at.technikum.swen3.paperless.shared.InvalidFileException;
import at.technikum.swen3.paperless.shared.NotFoundException;
import at.technikum.swen3.paperless.storage.DocumentStorage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.UUID;

@Service
@Transactional
public class DocumentServiceImpl implements DocumentService {
    private static final Logger log = LoggerFactory.getLogger(DocumentServiceImpl.class);
    private static final String PDF_CONTENT_TYPE = "application/pdf";
    private static final byte[] PDF_SIGNATURE = "%PDF-".getBytes(StandardCharsets.US_ASCII);
    private final DocumentRepository documentRepository;
    private final CategoryRepository categoryRepository;
    private final DocumentMapper mapper;
    private final OcrJobPublisher ocrJobPublisher;
    private final DocumentStorage documentStorage;
    private final DocumentSearch documentSearch;

    public DocumentServiceImpl(DocumentRepository documentRepository,
                               CategoryRepository categoryRepository,
                               DocumentMapper mapper,
                               OcrJobPublisher ocrJobPublisher,
                               DocumentStorage documentStorage,
                               DocumentSearch documentSearch) {
        this.documentRepository = documentRepository;
        this.categoryRepository = categoryRepository;
        this.mapper = mapper;
        this.ocrJobPublisher = ocrJobPublisher;
        this.documentStorage = documentStorage;
        this.documentSearch = documentSearch;
    }

    @Override
    public DocumentResponse upload(DocumentUploadRequest request, MultipartFile file) {
        requirePdf(file);
        Category category = findCategory(request.categoryId());
        String storageKey = UUID.randomUUID() + ".pdf";
        storeFile(storageKey, file);

        try {
            Document document = new Document(request.title().trim(), fileNameOf(file), PDF_CONTENT_TYPE,
                    file.getSize(), category);
            document.setStorageKey(storageKey);
            Document saved = documentRepository.save(document);
            log.info("Uploaded document id={} fileName={} size={} bytes storageKey={}",
                    saved.getId(), saved.getFileName(), saved.getFileSize(), storageKey);

            // Hand the document over to the OCR worker. If RabbitMQ is down, the exception
            // rolls back this transaction, so no document exists without an OCR job.
            ocrJobPublisher.publish(new OcrJobMessage(saved.getId(), saved.getFileName(),
                    saved.getContentType(), saved.getFileSize(), saved.getCreatedAt(), storageKey));
            return mapper.toResponse(saved);
        } catch (RuntimeException exception) {
            // The database rollback does not reach MinIO, so the stored file is removed by hand.
            removeFileQuietly(storageKey);
            throw exception;
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<DocumentResponse> findAll() {
        return documentRepository.findAll().stream().map(mapper::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public DocumentResponse findById(long id) { return mapper.toResponse(requireDocument(id)); }

    @Override
    public DocumentResponse update(long id, DocumentRequest request) {
        Document document = requireDocument(id);
        mapper.update(request, document);
        document.setTitle(request.title().trim());
        document.setFileName(request.fileName().trim());
        document.setContentType(request.contentType().trim());
        document.setCategory(findCategory(request.categoryId()));
        log.info("Updated document id={}", id);
        return mapper.toResponse(document);
    }

    @Override
    public void delete(long id) {
        Document document = requireDocument(id);
        documentRepository.delete(document);
        log.info("Deleted document id={}", id);
        if (document.getStorageKey() != null) {
            removeFileQuietly(document.getStorageKey());
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<DocumentResponse> search(String query) {
        if (query == null || query.isBlank()) {
            return List.of();
        }
        List<Long> ids = documentSearch.findDocumentIds(query.trim());
        // Load the documents from the database and keep the order of the search result (best match first).
        // Ids of documents that were deleted in the meantime are skipped.
        Map<Long, Document> documents = documentRepository.findAllById(ids).stream()
                .collect(Collectors.toMap(Document::getId, Function.identity()));
        return ids.stream().map(documents::get).filter(Objects::nonNull).map(mapper::toResponse).toList();
    }

    private void storeFile(String storageKey, MultipartFile file) {
        try (InputStream content = file.getInputStream()) {
            documentStorage.store(storageKey, content, file.getSize(), PDF_CONTENT_TYPE);
        } catch (IOException exception) {
            throw new InvalidFileException("File could not be read", exception);
        }
    }

    /** A leftover file in MinIO is not worth failing the request for, so it is only logged. */
    private void removeFileQuietly(String storageKey) {
        try {
            documentStorage.delete(storageKey);
        } catch (RuntimeException exception) {
            log.warn("Could not remove file {} from storage, it has to be cleaned up manually", storageKey);
        }
    }

    /** Accepts only non-empty files that really start with the PDF signature "%PDF-". */
    private void requirePdf(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new InvalidFileException("File must not be empty");
        }
        try (InputStream content = file.getInputStream()) {
            byte[] header = content.readNBytes(PDF_SIGNATURE.length);
            if (!Arrays.equals(header, PDF_SIGNATURE)) {
                log.warn("Rejected upload {}: not a PDF", file.getOriginalFilename());
                throw new InvalidFileException("Only PDF files are allowed");
            }
        } catch (IOException exception) {
            throw new InvalidFileException("File could not be read", exception);
        }
    }

    private String fileNameOf(MultipartFile file) {
        String name = file.getOriginalFilename();
        if (name == null || name.isBlank()) {
            return "document.pdf";
        }
        // Browsers on Windows may send a full path; keep only the file name.
        String fileName = name.substring(Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\')) + 1).trim();
        if (fileName.isEmpty()) {
            return "document.pdf";
        }
        return fileName.length() > 255 ? fileName.substring(fileName.length() - 255) : fileName;
    }

    private Document requireDocument(long id) {
        return documentRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Document " + id + " not found"));
    }

    private Category findCategory(Long id) {
        if (id == null) return null;
        return categoryRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Category " + id + " not found"));
    }
}
