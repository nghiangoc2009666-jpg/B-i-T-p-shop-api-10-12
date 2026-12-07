package vn.iotstar.service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import jakarta.annotation.PostConstruct;
import vn.iotstar.config.StorageProperties;

@Service
public class StorageService {
    private static final Set<String> ALLOWED = Set.of("png", "jpg", "jpeg", "gif", "webp");
    private final Path root;

    public StorageService(StorageProperties props) {
        this.root = Paths.get(props.getLocation()).toAbsolutePath().normalize();
    }

    @PostConstruct
    void init() throws IOException {
        Files.createDirectories(root);
    }

    /** Lưu file, trả về tên file đã lưu (null nếu không có file). */
    public String store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return null;
        }
        String original = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        int dot = original.lastIndexOf('.');
        String ext = dot < 0 ? "" : original.substring(dot + 1).toLowerCase().replaceAll("[^a-z0-9]", "");
        if (!ALLOWED.contains(ext)) {
            throw new IllegalArgumentException("Chỉ cho phép file ảnh: " + ALLOWED);
        }
        String name = UUID.randomUUID() + "." + ext;
        try (InputStream in = file.getInputStream()) {
            Files.copy(in, root.resolve(name), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new IllegalStateException("Không lưu được file", e);
        }
        return name;
    }

    public void deleteQuietly(String filename) {
        if (filename == null) {
            return;
        }
        try {
            Path f = root.resolve(filename).normalize();
            if (f.startsWith(root)) {
                Files.deleteIfExists(f);
            }
        } catch (IOException ignored) {
            // bỏ qua
        }
    }

    public Optional<Resource> load(String filename) {
        try {
            Path f = root.resolve(filename).normalize();
            if (!f.startsWith(root) || !Files.isReadable(f)) {
                return Optional.empty();
            }
            return Optional.of(new UrlResource(f.toUri()));
        } catch (Exception e) {
            return Optional.empty();
        }
    }
}
