package dev.kormova.storage;

import org.springframework.core.io.Resource;

/** Binary storage for uploads (resumes). Local disk today; an S3 implementation can be swapped in. */
public interface FileStorage {
    String store(byte[] bytes, String extension);

    Resource load(String key);

    void delete(String key);
}
