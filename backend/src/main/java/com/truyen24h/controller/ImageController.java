package com.truyen24h.controller;

import com.truyen24h.model.ChapterPage;
import com.truyen24h.repository.ChapterPageRepository;
import com.truyen24h.service.MinioStorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.Optional;

@RestController
@RequestMapping("/api/images")
@RequiredArgsConstructor
@Slf4j
@CrossOrigin(origins = "*")
public class ImageController {

    private final ChapterPageRepository chapterPageRepository;
    private final MinioStorageService storageService;

    /**
     * Serves the scrambled image bytes.
     * Note: Direct network inspection only reveals the encrypted pixel matrix noise!
     */
    @GetMapping("/page/{pageId}")
    public ResponseEntity<byte[]> getScrambledPageImage(@PathVariable("pageId") Long pageId) {
        Optional<ChapterPage> pageOpt = chapterPageRepository.findById(pageId);
        if (pageOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        ChapterPage page = pageOpt.get();
        try {
            byte[] imageBytes = storageService.getFile(page.getScrambledStoragePath());

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.IMAGE_PNG);
            headers.setContentLength(imageBytes.length);
            headers.setCacheControl("private, max-age=3600");
            headers.set("X-Content-Type-Options", "nosniff");
            headers.set("X-Encrypted-Format", "2D-Permutation-Matrix-Cipher");

            return new ResponseEntity<>(imageBytes, headers, HttpStatus.OK);
        } catch (IOException e) {
            log.error("Failed to read scrambled page image {}: {}", pageId, e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
}
