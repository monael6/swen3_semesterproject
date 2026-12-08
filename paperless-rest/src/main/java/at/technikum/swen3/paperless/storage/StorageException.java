package at.technikum.swen3.paperless.storage;

/** Storage-layer exception: a file could not be written to or removed from the object storage. */
public class StorageException extends RuntimeException {
    public StorageException(String message, Throwable cause) { super(message, cause); }
}
