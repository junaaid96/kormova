package dev.kormova.storage;

import dev.kormova.common.ApiException;
import dev.kormova.config.AppProperties;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

@Component
public class LocalFileStorage implements FileStorage {
    private final Path root;

    public LocalFileStorage(AppProperties props) {
        this.root = Path.of(props.storage().dir()).toAbsolutePath().normalize();
    }

    @Override
    public String store(byte[] bytes, String extension) {
        try {
            Files.createDirectories(root);
            var key = UUID.randomUUID() + "." + extension.replaceAll("[^a-z0-9]", "");
            Files.write(root.resolve(key), bytes);
            return key;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public Resource load(String key) {
        var path = root.resolve(key).normalize();
        if (!path.startsWith(root) || !Files.exists(path)) throw ApiException.notFound("File");
        return new FileSystemResource(path);
    }

    @Override
    public void delete(String key) {
        try {
            var path = root.resolve(key).normalize();
            if (path.startsWith(root)) Files.deleteIfExists(path);
        } catch (IOException ignored) {
            // best effort
        }
    }
}
