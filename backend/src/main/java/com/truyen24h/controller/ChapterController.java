package com.truyen24h.controller;

import com.truyen24h.dto.ChapterPageDto;
import com.truyen24h.model.Chapter;
import com.truyen24h.repository.ChapterRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping({"/api/chapter", "/api/chapters"})
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class ChapterController {

    private final ChapterRepository chapterRepository;

    @GetMapping("/{id}")
    public ResponseEntity<?> getChapterDetail(@PathVariable Long id) {
        Optional<Chapter> chapterOpt = chapterRepository.findById(id);
        if (chapterOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        Chapter chapter = chapterOpt.get();
        List<Chapter> siblings = chapterRepository.findByMangaIdOrderByChapterNumberAsc(chapter.getManga().getId());

        Long prevId = null;
        Long nextId = null;
        for (int i = 0; i < siblings.size(); i++) {
            if (siblings.get(i).getId().equals(chapter.getId())) {
                if (i > 0) prevId = siblings.get(i - 1).getId();
                if (i < siblings.size() - 1) nextId = siblings.get(i + 1).getId();
                break;
            }
        }

        Map<String, Object> resp = new HashMap<>();
        resp.put("id", chapter.getId());
        resp.put("chapterNumber", chapter.getChapterNumber());
        resp.put("title", chapter.getTitle());
        resp.put("slug", chapter.getSlug());
        resp.put("totalPages", chapter.getTotalPages());
        resp.put("mangaId", chapter.getManga().getId());
        resp.put("mangaTitle", chapter.getManga().getTitle());
        resp.put("mangaSlug", chapter.getManga().getSlug());
        resp.put("prevChapterId", prevId);
        resp.put("nextChapterId", nextId);

        List<Map<String, Object>> chapterList = siblings.stream().map(c -> {
            Map<String, Object> item = new HashMap<>();
            item.put("id", c.getId());
            item.put("chapterNumber", c.getChapterNumber());
            item.put("title", c.getTitle());
            return item;
        }).toList();
        resp.put("chapters", chapterList);

        return ResponseEntity.ok(resp);
    }

    @GetMapping("/{id}/pages")
    public ResponseEntity<?> getChapterPages(@PathVariable Long id) {
        Optional<Chapter> chapterOpt = chapterRepository.findById(id);
        if (chapterOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        Chapter chapter = chapterOpt.get();
        List<ChapterPageDto> pageDtos = chapter.getPages().stream().map(p -> ChapterPageDto.builder()
                .id(p.getId())
                .pageNumber(p.getPageNumber())
                .scrambledImageUrl("/api/images/" + p.getScrambledStoragePath())
                .origWidth(p.getOrigWidth())
                .origHeight(p.getOrigHeight())
                .scrambledWidth(p.getScrambledWidth())
                .scrambledHeight(p.getScrambledHeight())
                .build()).toList();

        return ResponseEntity.ok(pageDtos);
    }
}
