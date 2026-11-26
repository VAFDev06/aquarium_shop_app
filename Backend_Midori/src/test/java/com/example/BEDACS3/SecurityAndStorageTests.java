package com.example.BEDACS3;

import com.example.BEDACS3.Config.FileStorageUtil;
import com.example.BEDACS3.security.JwtUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class SecurityAndStorageTests {

    @Autowired
    private JwtUtils jwtUtils;

    @Test
    void jwtAccessAndRefreshTokensAreIsolated() {
        String email = "test@example.com";
        String accessToken = jwtUtils.generateToken(email);
        String refreshToken = jwtUtils.generateRefreshToken(email);

        assertEquals(email, jwtUtils.getEmailFromToken(accessToken));
        assertEquals(email, jwtUtils.getEmailFromToken(refreshToken));

        assertTrue(jwtUtils.validateAccessToken(accessToken));
        assertFalse(jwtUtils.validateRefreshToken(accessToken));

        assertTrue(jwtUtils.validateRefreshToken(refreshToken));
        assertFalse(jwtUtils.validateAccessToken(refreshToken));
    }

    @Test
    void fileStorageRejectsUnsupportedExtensionsAndSanitizesTraversal(@TempDir Path tempDir) throws Exception {
        FileStorageUtil util = new FileStorageUtil();
        util.setUploadDir(tempDir.toString());

        MockMultipartFile scriptFile = new MockMultipartFile(
                "file", "shell.jsp", "text/plain", "malicious".getBytes()
        );
        assertThrows(IllegalArgumentException.class, () -> FileStorageUtil.saveImage(scriptFile));

        MockMultipartFile traversalImage = new MockMultipartFile(
                "file", "../../outside.jpg", "image/jpeg", new byte[]{1, 2, 3}
        );
        String savedName = FileStorageUtil.saveImage(traversalImage);
        assertFalse(savedName.contains(".."));
        assertFalse(savedName.contains("/"));
        assertFalse(savedName.contains("\\"));

        Path savedFile = tempDir.resolve(savedName).normalize();
        assertTrue(savedFile.startsWith(tempDir.toAbsolutePath().normalize()));
        assertTrue(Files.exists(savedFile));

        // Restore default upload dir
        util.setUploadDir("upload");
    }
}
