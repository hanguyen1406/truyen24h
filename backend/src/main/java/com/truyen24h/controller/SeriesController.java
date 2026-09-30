package com.truyen24h.controller;

import com.truyen24h.model.Follow;
import com.truyen24h.model.Manga;
import com.truyen24h.repository.CommentRepository;
import com.truyen24h.repository.FollowRepository;
import com.truyen24h.repository.MangaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.format.DateTimeFormatter;
import java.util.*;

@RestController
@RequestMapping("/api/series")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class SeriesController {

    private final MangaRepository mangaRepository;
    private final CommentRepository commentRepository;
    private final FollowRepository followRepository;

    @GetMapping("/homepage")
    public ResponseEntity<?> getHomepageSeries(
            @RequestParam(required = false, defaultValue = "10") int limit,
            @RequestParam(required = false, defaultValue = "1") int page
    ) {
        List<Manga> mangas = mangaRepository.findTop10ByOrderByUpdatedAtDesc();
        List<Map<String, Object>> data = new ArrayList<>();

        for (Manga m : mangas) {
            Map<String, Object> item = new HashMap<>();
            item.put("title", m.getTitle());
            item.put("uuid", m.getSlug());
            item.put("last_chapter_updated_at", m.getUpdatedAt().format(DateTimeFormatter.ISO_DATE_TIME));

            List<Map<String, Object>> chaptersList = new ArrayList<>();
            if (m.getChapters() != null) {
                m.getChapters().stream()
                        .sorted((a, b) -> Double.compare(b.getChapterNumber(), a.getChapterNumber()))
                        .limit(3)
                        .forEach(ch -> {
                            Map<String, Object> chMap = new HashMap<>();
                            chMap.put("uuid", String.valueOf(ch.getId()));
                            chMap.put("title", "Chương " + ch.getChapterNumber() + (ch.getTitle() != null && !ch.getTitle().isEmpty() ? ": " + ch.getTitle() : ""));
                            chMap.put("md_updated_at", ch.getCreatedAt().format(DateTimeFormatter.ISO_DATE_TIME));
                            chaptersList.add(chMap);
                        });
            }
            item.put("chapters", chaptersList);
            data.add(item);
        }

        return ResponseEntity.ok(Map.of("data", data));
    }

    @PostMapping("/check-info")
    public ResponseEntity<?> checkInfo(@RequestBody Map<String, Object> body) {
        String seriesUuid = (String) body.getOrDefault("series_uuid", "");
        String username = (String) body.getOrDefault("username", "guest");

        boolean followed = followRepository.existsByUsernameAndMangaSlug(username, seriesUuid);
        int commentCount = commentRepository.findByTypeAndTypeIdOrderByCreatedAtDesc("series", seriesUuid).size();

        Map<String, Object> resp = new HashMap<>();
        resp.put("followed", followed);
        resp.put("comment_count", commentCount);
        return ResponseEntity.ok(resp);
    }

    @PostMapping("/follow")
    public ResponseEntity<?> followOrUnfollow(@RequestBody Map<String, Object> body) {
        String seriesUuid = (String) body.getOrDefault("series_uuid", "");
        String username = (String) body.getOrDefault("username", "reader");

        Optional<Follow> existing = followRepository.findByUsernameAndMangaSlug(username, seriesUuid);
        if (existing.isPresent()) {
            followRepository.delete(existing.get());
            return ResponseEntity.ok(Map.of("followed", false, "message", "Đã bỏ theo dõi truyện"));
        } else {
            Optional<Manga> mangaOpt = mangaRepository.findBySlug(seriesUuid);
            String title = mangaOpt.map(Manga::getTitle).orElse(seriesUuid);
            String cover = mangaOpt.map(Manga::getCoverUrl).orElse("");

            Follow follow = Follow.builder()
                    .username(username)
                    .mangaSlug(seriesUuid)
                    .mangaTitle(title)
                    .coverUrl(cover)
                    .build();
            followRepository.save(follow);
            return ResponseEntity.ok(Map.of("followed", true, "message", "Đã thêm vào danh sách theo dõi"));
        }
    }
}
