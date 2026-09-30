package com.truyen24h.controller;

import com.truyen24h.dto.MangaDto;
import com.truyen24h.service.MangaService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/manga")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class MangaController {

    private final MangaService mangaService;

    @GetMapping
    public ResponseEntity<List<MangaDto>> getAllMangas(
            @RequestParam(required = false, name = "q") String q,
            @RequestParam(required = false, name = "genre") String genre
    ) {
        if (q != null && !q.trim().isEmpty()) {
            return ResponseEntity.ok(mangaService.search(q.trim()));
        }
        if (genre != null && !genre.trim().isEmpty()) {
            return ResponseEntity.ok(mangaService.search(genre.trim()));
        }
        return ResponseEntity.ok(mangaService.getAllMangas());
    }

    @GetMapping("/featured")
    public ResponseEntity<List<MangaDto>> getFeaturedMangas() {
        return ResponseEntity.ok(mangaService.getTopMangas());
    }

    @GetMapping("/latest")
    public ResponseEntity<List<MangaDto>> getLatestMangas() {
        return ResponseEntity.ok(mangaService.getLatestUpdated());
    }

    @GetMapping("/search")
    public ResponseEntity<List<MangaDto>> searchMangas(@RequestParam("q") String query) {
        return ResponseEntity.ok(mangaService.search(query));
    }

    @GetMapping("/{slug}")
    public ResponseEntity<MangaDto> getMangaBySlug(@PathVariable("slug") String slug) {
        return mangaService.getMangaBySlug(slug)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/{slug}/chapters")
    public ResponseEntity<?> getChaptersByMangaSlug(@PathVariable("slug") String slug) {
        return mangaService.getMangaBySlug(slug)
                .map(manga -> ResponseEntity.ok(manga.getChapters()))
                .orElse(ResponseEntity.notFound().build());
    }
}
