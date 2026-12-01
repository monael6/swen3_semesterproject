package at.technikum.swen3.ocrworker;

/** A document file could not be loaded from the object storage. */
public class StorageException extends RuntimeException {
    public StorageException(String message, Throwable cause) { super(message, cause); }
}
