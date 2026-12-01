package at.technikum.swen3.paperless.document;

import at.technikum.swen3.paperless.category.Category;
import at.technikum.swen3.paperless.category.CategoryRepository;
import at.technikum.swen3.paperless.messaging.OcrJobMessage;
import at.technikum.swen3.paperless.messaging.OcrJobPublisher;
import at.technikum.swen3.paperless.messaging.QueuePublishException;
import at.technikum.swen3.paperless.search.DocumentSearch;
import at.technikum.swen3.paperless.search.SearchException;
import at.technikum.swen3.paperless.shared.InvalidFileException;
import at.technikum.swen3.paperless.shared.NotFoundException;
import at.technikum.swen3.paperless.storage.DocumentStorage;
import at.technikum.swen3.paperless.storage.StorageException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.mock.web.MockMultipartFile;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DocumentServiceImplTest {
    @Mock DocumentRepository documentRepository;
    @Mock CategoryRepository categoryRepository;
    @Mock OcrJobPublisher ocrJobPublisher;
    @Mock DocumentStorage documentStorage;
    @Mock DocumentSearch documentSearch;
    private DocumentServiceImpl service;

    private static MockMultipartFile pdf(String name) {
        return new MockMultipartFile("file", name, "application/pdf", "%PDF-1.4 test".getBytes());
    }

    @BeforeEach
    void setUp() {
        service = new DocumentServiceImpl(documentRepository, categoryRepository,
                Mappers.getMapper(DocumentMapper.class), ocrJobPublisher, documentStorage, documentSearch);
    }

    @Test
    void uploadSavesPdfWithMetadataFromFile() {
        Category category = new Category("Invoices");
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(documentRepository.save(any(Document.class))).thenAnswer(call -> call.getArgument(0));
        DocumentResponse response = service.upload(new DocumentUploadRequest(" Invoice ", 1L), pdf("invoice.pdf"));
        assertEquals("Invoice", response.title());
        assertEquals("invoice.pdf", response.fileName());
        assertEquals("application/pdf", response.contentType());
        assertEquals(13L, response.fileSize());
        assertEquals("Invoices", response.categoryName());
        verify(documentRepository).save(any(Document.class));
    }

    @Test
    void uploadSendsOcrJobWithDocumentData() {
        when(documentRepository.save(any(Document.class))).thenAnswer(call -> call.getArgument(0));
        service.upload(new DocumentUploadRequest("Invoice", null), pdf("invoice.pdf"));

        ArgumentCaptor<OcrJobMessage> message = ArgumentCaptor.forClass(OcrJobMessage.class);
        verify(ocrJobPublisher).publish(message.capture());
        assertEquals("invoice.pdf", message.getValue().fileName());
        assertEquals("application/pdf", message.getValue().contentType());
        assertEquals(13L, message.getValue().fileSize());
        assertNotNull(message.getValue().uploadedAt());
        assertNotNull(message.getValue().storageKey());
    }

    @Test
    void uploadStoresFileInStorageUnderSameKeyAsDocument() {
        when(documentRepository.save(any(Document.class))).thenAnswer(call -> call.getArgument(0));
        service.upload(new DocumentUploadRequest("Invoice", null), pdf("invoice.pdf"));

        ArgumentCaptor<String> key = ArgumentCaptor.forClass(String.class);
        verify(documentStorage).store(key.capture(), any(), eq(13L), eq("application/pdf"));
        ArgumentCaptor<Document> saved = ArgumentCaptor.forClass(Document.class);
        verify(documentRepository).save(saved.capture());
        assertEquals(key.getValue(), saved.getValue().getStorageKey());
        assertTrue(key.getValue().endsWith(".pdf"));
    }

    @Test
    void uploadRemovesStoredFileWhenQueueIsUnavailable() {
        when(documentRepository.save(any(Document.class))).thenAnswer(call -> call.getArgument(0));
        doThrow(new QueuePublishException("down", null)).when(ocrJobPublisher).publish(any());
        assertThrows(QueuePublishException.class,
                () -> service.upload(new DocumentUploadRequest("Invoice", null), pdf("invoice.pdf")));

        ArgumentCaptor<String> key = ArgumentCaptor.forClass(String.class);
        verify(documentStorage).store(key.capture(), any(), anyLong(), any());
        verify(documentStorage).delete(key.getValue());
    }

    @Test
    void uploadFailsWithoutSavingWhenStorageIsUnavailable() {
        doThrow(new StorageException("down", null)).when(documentStorage).store(any(), any(), anyLong(), any());
        assertThrows(StorageException.class,
                () -> service.upload(new DocumentUploadRequest("Invoice", null), pdf("invoice.pdf")));
        verifyNoInteractions(documentRepository, ocrJobPublisher);
    }

    @Test
    void uploadFailsWhenQueueIsUnavailable() {
        when(documentRepository.save(any(Document.class))).thenAnswer(call -> call.getArgument(0));
        doThrow(new QueuePublishException("down", null)).when(ocrJobPublisher).publish(any());
        assertThrows(QueuePublishException.class,
                () -> service.upload(new DocumentUploadRequest("Invoice", null), pdf("invoice.pdf")));
    }

    @Test
    void uploadAllowsDocumentWithoutCategory() {
        when(documentRepository.save(any(Document.class))).thenAnswer(call -> call.getArgument(0));
        DocumentResponse response = service.upload(new DocumentUploadRequest("Notes", null), pdf("notes.pdf"));
        assertNull(response.categoryId());
    }

    @Test
    void uploadKeepsOnlyFileNameFromPath() {
        when(documentRepository.save(any(Document.class))).thenAnswer(call -> call.getArgument(0));
        DocumentResponse response = service.upload(new DocumentUploadRequest("Scan", null),
                pdf("C:\\Users\\me\\scan.pdf"));
        assertEquals("scan.pdf", response.fileName());
    }

    @Test
    void uploadRejectsEmptyFile() {
        MockMultipartFile empty = new MockMultipartFile("file", "empty.pdf", "application/pdf", new byte[0]);
        assertThrows(InvalidFileException.class,
                () -> service.upload(new DocumentUploadRequest("Empty", null), empty));
        verifyNoInteractions(documentRepository, ocrJobPublisher, documentStorage, documentSearch);
    }

    @Test
    void uploadRejectsFileThatIsNotPdf() {
        MockMultipartFile text = new MockMultipartFile("file", "fake.pdf", "application/pdf", "hello".getBytes());
        assertThrows(InvalidFileException.class,
                () -> service.upload(new DocumentUploadRequest("Fake", null), text));
        verifyNoInteractions(documentRepository, ocrJobPublisher);
    }

    @Test
    void findAllMapsDocuments() {
        when(documentRepository.findAll()).thenReturn(List.of(
                new Document("One", "one.pdf", "application/pdf", null),
                new Document("Two", "two.pdf", "application/pdf", null)));
        assertEquals(2, service.findAll().size());
    }

    @Test
    void findByIdReturnsDocument() {
        when(documentRepository.findById(1L)).thenReturn(Optional.of(
                new Document("Invoice", "invoice.pdf", "application/pdf", null)));
        assertEquals("Invoice", service.findById(1L).title());
    }

    @Test
    void updateChangesDocument() {
        Document document = new Document("Old", "old.pdf", "application/pdf", null);
        Category category = new Category("Invoices");
        when(documentRepository.findById(1L)).thenReturn(Optional.of(document));
        when(categoryRepository.findById(2L)).thenReturn(Optional.of(category));
        DocumentResponse response = service.update(1L,
                new DocumentRequest("New", "new.pdf", "application/pdf", 2L));
        assertEquals("New", response.title());
        assertEquals("Invoices", response.categoryName());
    }

    @Test
    void updateWithoutCategoryRemovesExistingCategory() {
        Document document = new Document("Old", "old.pdf", "application/pdf", new Category("Old category"));
        when(documentRepository.findById(1L)).thenReturn(Optional.of(document));

        DocumentResponse response = service.update(1L,
                new DocumentRequest("New", "new.pdf", "application/pdf", null));

        assertEquals("New", response.title());
        assertNull(response.categoryId());
        assertNull(response.categoryName());
    }

    @Test
    void deleteUsesRepository() {
        Document document = new Document("Invoice", "invoice.pdf", "application/pdf", null);
        when(documentRepository.findById(1L)).thenReturn(Optional.of(document));
        service.delete(1L);
        verify(documentRepository).delete(document);
        verifyNoInteractions(documentStorage);
    }

    @Test
    void deleteAlsoRemovesStoredFile() {
        Document document = new Document("Invoice", "invoice.pdf", "application/pdf", null);
        document.setStorageKey("abc.pdf");
        when(documentRepository.findById(1L)).thenReturn(Optional.of(document));
        service.delete(1L);
        verify(documentStorage).delete("abc.pdf");
    }

    @Test
    void deleteSucceedsEvenIfFileCannotBeRemoved() {
        Document document = new Document("Invoice", "invoice.pdf", "application/pdf", null);
        document.setStorageKey("abc.pdf");
        when(documentRepository.findById(1L)).thenReturn(Optional.of(document));
        doThrow(new StorageException("down", null)).when(documentStorage).delete("abc.pdf");
        assertDoesNotThrow(() -> service.delete(1L));
        verify(documentRepository).delete(document);
    }

    @Test
    void missingDocumentThrowsNotFound() {
        when(documentRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(NotFoundException.class, () -> service.findById(99L));
    }

    @Test
    void missingCategoryThrowsNotFound() {
        when(categoryRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(NotFoundException.class, () -> service.upload(
                new DocumentUploadRequest("Invoice", 99L), pdf("invoice.pdf")));
    }

    private static Document documentWithId(long id, String title) {
        Document document = new Document(title, title.toLowerCase() + ".pdf", "application/pdf", null);
        ReflectionTestUtils.setField(document, "id", id);
        return document;
    }

    @Test
    void searchReturnsDocumentsInOrderOfSearchResult() {
        when(documentSearch.findDocumentIds("hello")).thenReturn(List.of(2L, 1L));
        when(documentRepository.findAllById(List.of(2L, 1L)))
                .thenReturn(List.of(documentWithId(1L, "First"), documentWithId(2L, "Second")));

        List<DocumentResponse> result = service.search(" hello ");

        assertEquals(List.of("Second", "First"), result.stream().map(DocumentResponse::title).toList());
    }

    @Test
    void searchSkipsDocumentsThatNoLongerExist() {
        when(documentSearch.findDocumentIds("hello")).thenReturn(List.of(1L, 99L));
        when(documentRepository.findAllById(List.of(1L, 99L))).thenReturn(List.of(documentWithId(1L, "First")));

        assertEquals(1, service.search("hello").size());
    }

    @Test
    void searchWithBlankQueryReturnsNothing() {
        assertTrue(service.search("  ").isEmpty());
        assertTrue(service.search(null).isEmpty());
        verifyNoInteractions(documentSearch);
    }

    @Test
    void searchPassesSearchErrorsOn() {
        when(documentSearch.findDocumentIds("hello")).thenThrow(new SearchException("down", null));
        assertThrows(SearchException.class, () -> service.search("hello"));
    }
}
