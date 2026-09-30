package com.truyen24h.controller;

import com.truyen24h.dto.ChapterPageDto;
import com.truyen24h.dto.ChapterSessionResponse;
import com.truyen24h.dto.VerifySignatureRequest;
import com.truyen24h.model.Chapter;
import com.truyen24h.model.ChapterPage;
import com.truyen24h.repository.ChapterPageRepository;
import com.truyen24h.service.AntiBotSecurityService;
import com.truyen24h.service.JwtService;
import com.truyen24h.service.MangaService;
import com.truyen24h.service.MinioStorageService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/reader")
@RequiredArgsConstructor
@Slf4j
@CrossOrigin(origins = "*")
public class ReaderSecurityController {

    private final AntiBotSecurityService antiBotService;
    private final MangaService mangaService;
    private final MinioStorageService storageService;
    private final ChapterPageRepository chapterPageRepository;
    private final JwtService jwtService;

    /**
     * Endpoint called by the Bytecode VM to authenticate browser environment,
     * verify signature and obtain the chapter decryption seed.
     */
    @PostMapping("/verify-session")
    public ResponseEntity<ChapterSessionResponse> verifyReaderSession(
            @RequestBody VerifySignatureRequest request,
            HttpServletRequest servletRequest) {

        String clientIp = servletRequest.getRemoteAddr();
        String userAgent = servletRequest.getHeader("User-Agent");

        // Verify cryptographic signature generated in VM and evaluate anti-bot metrics
        AntiBotSecurityService.VerificationResult result = antiBotService.verifyReaderRequest(request, clientIp, userAgent);

        if (!result.valid) {
            log.warn("Blocked bot or invalid signature from IP {}: {}", clientIp, result.reason);
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(
                    ChapterSessionResponse.builder()
                            .verified(false)
                            .message("TRUY CẬP BỊ CHẶN: " + result.reason)
                            .build()
            );
        }

        // Parse chapter ID
        Long chapterId;
        try {
            chapterId = Long.parseLong(request.getChapterId());
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().body(
                    ChapterSessionResponse.builder()
                            .verified(false)
                            .message("Mã chương truyện không hợp lệ")
                            .build()
            );
        }

        Optional<Chapter> chapterOpt = mangaService.getChapterById(chapterId);
        if (chapterOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(
                    ChapterSessionResponse.builder()
                            .verified(false)
                            .message("Không tìm thấy chương truyện")
                            .build()
            );
        }

        Chapter chapter = chapterOpt.get();
        List<ChapterPageDto> pages = mangaService.getPagesForChapter(chapterId);

        // Generate signed session token
        String sessionToken = jwtService.generateSessionToken(String.valueOf(chapterId), request.getFingerprint());
        long expiresAt = System.currentTimeMillis() + 3600000;

        return ResponseEntity.ok(
                ChapterSessionResponse.builder()
                        .verified(true)
                        .message("Xác thực môi trường trình duyệt thành công qua máy ảo VM")
                        .sessionToken(sessionToken)
                        .chapterId(chapter.getId())
                        .chapterNumber(chapter.getChapterNumber())
                        .chapterTitle(chapter.getTitle())
                        .mangaTitle(chapter.getManga().getTitle())
                        .mangaSlug(chapter.getManga().getSlug())
                        .matrixSeed(chapter.getMatrixSeed())
                        .pages(pages)
                        .expiresAt(expiresAt)
                        .build()
        );
    }
}
