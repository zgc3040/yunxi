package com.yunxi.ai.module.system;

import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

@RestController
@RequestMapping("/uploads/images")
public class UploadedFileController {

    @GetMapping("/{filename:.+}")
    public ResponseEntity<Resource> image(@PathVariable String filename) throws MalformedURLException {
        if (!StringUtils.hasText(filename) || filename.contains("..") || filename.contains("/") || filename.contains("\\")) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
        Path uploadDir = Paths.get(System.getProperty("user.dir"), "uploads", "images").toAbsolutePath().normalize();
        Path imagePath = uploadDir.resolve(filename).normalize();
        if (!imagePath.startsWith(uploadDir) || !Files.exists(imagePath) || !Files.isRegularFile(imagePath)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }

        Resource resource = new UrlResource(imagePath.toUri());
        String contentType = contentType(imagePath);
        return ResponseEntity.ok()
                .header(HttpHeaders.CACHE_CONTROL, "public, max-age=31536000")
                .contentType(MediaType.parseMediaType(contentType))
                .body(resource);
    }

    private String contentType(Path imagePath) {
        try {
            String detected = Files.probeContentType(imagePath);
            return StringUtils.hasText(detected) ? detected : MediaType.APPLICATION_OCTET_STREAM_VALUE;
        } catch (IOException ex) {
            return MediaType.APPLICATION_OCTET_STREAM_VALUE;
        }
    }
}
