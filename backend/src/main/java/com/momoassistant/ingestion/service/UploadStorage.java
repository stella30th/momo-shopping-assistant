package com.momoassistant.ingestion.service;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import com.momoassistant.common.config.AppProperties;
import com.momoassistant.common.web.BusinessException;

/** Stores uploaded receipt images on the local volume. */
@Component
public class UploadStorage {

    /** Image types Gemini accepts. */
    public static final Map<String, String> IMAGE_TYPES = Map.of(
            "image/jpeg", "jpg",
            "image/png", "png",
            "image/webp", "webp",
            "image/heic", "heic",
            "image/heif", "heif");

    private final Path root;

    public UploadStorage(AppProperties props) {
        this.root = Path.of(props.uploads().dir()).toAbsolutePath().normalize();
    }

    public record Stored(String relativePath, String mimeType, byte[] bytes) {}

    public Stored saveImage(long userId, MultipartFile file) {
        String mime = file.getContentType() == null ? "" : file.getContentType().toLowerCase();
        String ext = IMAGE_TYPES.get(mime);
        if (ext == null || file.isEmpty()) {
            throw new BusinessException("UNSUPPORTED_IMAGE", "Chỉ nhận ảnh JPG, PNG, WEBP hoặc HEIC");
        }
        try {
            byte[] bytes = file.getBytes();
            String relative = userId + "/" + UUID.randomUUID() + "." + ext;
            Path target = root.resolve(relative).normalize();
            Files.createDirectories(target.getParent());
            Files.write(target, bytes);
            return new Stored(relative, mime, bytes);
        } catch (IOException e) {
            throw new UncheckedIOException("Không lưu được ảnh", e);
        }
    }
}
