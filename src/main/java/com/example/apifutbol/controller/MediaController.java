package com.example.apifutbol.controller;

import com.example.apifutbol.service.MediaStorageService;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.InputStream;
import java.time.Duration;

@RestController
public class MediaController {
    private final MediaStorageService mediaStorage;

    public MediaController(MediaStorageService mediaStorage) {
        this.mediaStorage = mediaStorage;
    }

    @GetMapping("/media")
    public ResponseEntity<InputStreamResource> getImage(@RequestParam String path) {
        String cleanPath = path.trim();
        InputStream stream = mediaStorage.open(cleanPath);
        MediaType contentType = cleanPath.endsWith(".png") ? MediaType.IMAGE_PNG
                : cleanPath.endsWith(".webp") ? MediaType.parseMediaType("image/webp") : MediaType.IMAGE_JPEG;
        return ResponseEntity.ok()
                .contentType(contentType)
                .cacheControl(CacheControl.maxAge(Duration.ofDays(1)).cachePublic())
                .header("X-Content-Type-Options", "nosniff")
                .body(new InputStreamResource(stream));
    }

}
