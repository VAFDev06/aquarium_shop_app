package com.example.BEDACS3.Config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Component
public class FileStorageUtil {

    private static final Set<String> ALLOWED_IMAGE_EXTENSIONS = Set.of(
            ".jpg", ".jpeg", ".png", ".webp", ".gif"
    );

    private static volatile String uploadDir = System.getenv().getOrDefault("UPLOAD_DIR", "upload");

    @Value("${app.upload.dir:upload}")
    public void setUploadDir(String dir) {
        if (dir != null && !dir.isBlank()) {
            uploadDir = dir;
        }
    }

    public static String saveImage(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Uploaded file is empty.");
        }

        String originalName = file.getOriginalFilename();
        String baseName = (originalName == null || originalName.isBlank())
                ? "image.jpg"
                : Paths.get(originalName).getFileName().toString();

        // Sanitize filename to prevent path traversal or special characters
        String safeBaseName = baseName.replaceAll("[^a-zA-Z0-9._-]", "_");
        int dotIndex = safeBaseName.lastIndexOf('.');
        String extension = dotIndex >= 0
                ? safeBaseName.substring(dotIndex).toLowerCase(Locale.ROOT)
                : "";

        if (!ALLOWED_IMAGE_EXTENSIONS.contains(extension)) {
            throw new IllegalArgumentException("Unsupported image file type. Allowed: jpg, jpeg, png, webp, gif.");
        }

        String fileName = System.currentTimeMillis() + "_" + UUID.randomUUID().toString().substring(0, 8) + "_" + safeBaseName;

        Path baseDir = Paths.get(uploadDir).toAbsolutePath().normalize();
        Files.createDirectories(baseDir);

        Path targetPath = baseDir.resolve(fileName).normalize();
        if (!targetPath.startsWith(baseDir)) {
            throw new SecurityException("Invalid upload file path.");
        }

        Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);
        return fileName;
    }
}
