package at.technikum.swen3.paperless.document;

import at.technikum.swen3.paperless.category.Category;
import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "documents")
public class Document {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, length = 255)
    private String fileName;

    @Column(nullable = false, length = 100)
    private String contentType;

    private Long fileSize;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    /** Name of the original file in the object storage (MinIO). */
    @Column(length = 100)
    private String storageKey;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    private Category category;

    protected Document() {}

    public Document(String title, String fileName, String contentType, Category category) {
        this.title = title;
        this.fileName = fileName;
        this.contentType = contentType;
        this.category = category;
        this.createdAt = Instant.now();
    }

    public Document(String title, String fileName, String contentType, long fileSize, Category category) {
        this(title, fileName, contentType, category);
        this.fileSize = fileSize;
    }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public String getFileName() { return fileName; }
    public String getContentType() { return contentType; }
    public Long getFileSize() { return fileSize; }
    public Instant getCreatedAt() { return createdAt; }
    public Category getCategory() { return category; }
    public String getStorageKey() { return storageKey; }
    public void setTitle(String title) { this.title = title; }
    public void setFileName(String fileName) { this.fileName = fileName; }
    public void setContentType(String contentType) { this.contentType = contentType; }
    public void setCategory(Category category) { this.category = category; }
    public void setStorageKey(String storageKey) { this.storageKey = storageKey; }
}
