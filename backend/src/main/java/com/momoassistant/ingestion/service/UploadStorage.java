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
        if (file.isEmpty()) {
            throw new BusinessException("UNSUPPORTED_IMAGE", "Ảnh trống, hãy chụp hoặc chọn lại");
        }
        try {
            byte[] bytes = file.getBytes();
            String mime = file.getContentType() == null ? "" : file.getContentType().toLowerCase();
            if (!IMAGE_TYPES.containsKey(mime)) {
                // Some phones send photos as application/octet-stream or with no type: look at the bytes.
                mime = sniff(bytes);
            }
            String ext = IMAGE_TYPES.get(mime);
            if (ext == null) {
                throw new BusinessException("UNSUPPORTED_IMAGE", "Chỉ nhận ảnh JPG, PNG, WEBP hoặc HEIC");
            }
            String relative = userId + "/" + UUID.randomUUID() + "." + ext;
            Path target = root.resolve(relative).normalize();
            Files.createDirectories(target.getParent());
            Files.write(target, bytes);
            return new Stored(relative, mime, bytes);
        } catch (IOException e) {
            throw new UncheckedIOException("Không lưu được ảnh", e);
        }
    }

    /** Image type from the file signature, or "" when it is not one Gemini accepts. */
    static String sniff(byte[] b) {
        if (b.length >= 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF) {
            return "image/jpeg";
        }
        if (b.length >= 8 && (b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G') {
            return "image/png";
        }
        if (b.length >= 12 && b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F'
                && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P') {
            return "image/webp";
        }
        if (b.length >= 12 && b[4] == 'f' && b[5] == 't' && b[6] == 'y' && b[7] == 'p') {
            String brand = new String(b, 8, 4, java.nio.charset.StandardCharsets.US_ASCII);
            if (brand.startsWith("hei") || brand.startsWith("hev")) {
                return "image/heic";
            }
            if (brand.startsWith("mif") || brand.startsWith("msf")) {
                return "image/heif";
            }
        }
        return "";
    }
}
