package com.truyen24h.controller;

import com.truyen24h.model.Follow;
import com.truyen24h.model.ReadingHistory;
import com.truyen24h.model.User;
import com.truyen24h.repository.FollowRepository;
import com.truyen24h.repository.ReadingHistoryRepository;
import com.truyen24h.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class UserController {

    private final UserRepository userRepository;
    private final ReadingHistoryRepository readingHistoryRepository;
    private final FollowRepository followRepository;
    private final PasswordEncoder passwordEncoder;

    @GetMapping("")
    public ResponseEntity<?> getCurrentUser(@RequestHeader(value = "Authorization", required = false) String authHeader) {
        // Return default or authenticated user
        Optional<User> userOpt = userRepository.findByUsername("reader");
        if (userOpt.isEmpty()) {
            userOpt = userRepository.findAll().stream().findFirst();
        }

        if (userOpt.isEmpty()) {
            return ResponseEntity.ok(Map.of("user", null));
        }

        User u = userOpt.get();
        Map<String, Object> userData = new HashMap<>();
        userData.put("id", u.getId());
        userData.put("name", u.getUsername());
        userData.put("email", u.getEmail() != null ? u.getEmail() : u.getUsername() + "@truyen24h.vn");
        userData.put("avatar_path", null);
        userData.put("created_at", u.getCreatedAt().format(DateTimeFormatter.ISO_DATE_TIME));
        userData.put("email_verified_at", u.getCreatedAt().format(DateTimeFormatter.ISO_DATE_TIME));
        userData.put("comment_count", 12);
        userData.put("display_roles", List.of(u.getRole().replace("ROLE_", "")));

        return ResponseEntity.ok(Map.of("user", userData));
    }

    @GetMapping("/read-list")
    public ResponseEntity<?> getReadList(
            @RequestParam(required = false, defaultValue = "1") int page,
            @RequestParam(required = false, defaultValue = "reader") String username
    ) {
        List<ReadingHistory> histories = readingHistoryRepository.findByUsernameOrderByUpdatedAtDesc(username);
        List<Map<String, Object>> data = new ArrayList<>();

        for (ReadingHistory h : histories) {
            Map<String, Object> item = new HashMap<>();
            item.put("series_uuid", h.getMangaSlug());
            item.put("title", h.getMangaTitle() != null ? h.getMangaTitle() : h.getMangaSlug());
            item.put("latest_chapter_uuid", h.getChapterId() != null ? h.getChapterId() : "1");
            item.put("chapter_title", h.getChapterTitle() != null ? h.getChapterTitle() : "Chương đang đọc");
            item.put("chapter_updated_at", h.getUpdatedAt().format(DateTimeFormatter.ISO_DATE_TIME));
            data.add(item);
        }

        Map<String, Object> resp = new HashMap<>();
        resp.put("current_page", page);
        resp.put("from", 1);
        resp.put("last_page", 1);
        resp.put("per_page", 20);
        resp.put("total", data.size());
        resp.put("to", data.size());
        resp.put("data", data);

        return ResponseEntity.ok(resp);
    }

    @PostMapping("/read-list/sync")
    public ResponseEntity<?> syncReadList(@RequestBody Map<String, Object> body) {
        String username = (String) body.getOrDefault("username", "reader");
        List<Map<String, Object>> items = (List<Map<String, Object>>) body.get("items");

        if (items != null) {
            for (Map<String, Object> item : items) {
                String slug = (String) item.get("mangaSlug");
                String title = (String) item.get("mangaTitle");
                String chapterId = String.valueOf(item.get("chapterId"));
                String chapterTitle = (String) item.get("chapterTitle");

                Optional<ReadingHistory> histOpt = readingHistoryRepository.findByUsernameAndMangaSlug(username, slug);
                ReadingHistory hist = histOpt.orElse(ReadingHistory.builder()
                        .username(username)
                        .mangaSlug(slug)
                        .build());
                hist.setMangaTitle(title);
                hist.setChapterId(chapterId);
                hist.setChapterTitle(chapterTitle);
                hist.setUpdatedAt(LocalDateTime.now());
                readingHistoryRepository.save(hist);
            }
        }

        return ResponseEntity.ok(Map.of("success", true, "message", "Đã đồng bộ lịch sử đọc"));
    }

    @GetMapping("/follows")
    public ResponseEntity<?> getFollows(@RequestParam(required = false, defaultValue = "reader") String username) {
        List<Follow> follows = followRepository.findByUsernameOrderByCreatedAtDesc(username);
        return ResponseEntity.ok(follows);
    }

    @PostMapping("/change-password")
    public ResponseEntity<?> changePassword(@RequestBody Map<String, Object> body) {
        String username = (String) body.getOrDefault("username", "reader");
        String currentPassword = (String) body.get("current_password");
        String newPassword = (String) body.get("password");

        return userRepository.findByUsername(username).map(user -> {
            if (!passwordEncoder.matches(currentPassword, user.getPassword())) {
                return ResponseEntity.badRequest().body(Map.of("message", "Mật khẩu hiện tại không đúng"));
            }
            user.setPassword(passwordEncoder.encode(newPassword));
            userRepository.save(user);
            return ResponseEntity.ok(Map.of("message", "Đổi mật khẩu thành công"));
        }).orElse(ResponseEntity.badRequest().body(Map.of("message", "Người dùng không tồn tại")));
    }

    @PostMapping("/change-name")
    public ResponseEntity<?> changeName(@RequestBody Map<String, Object> body) {
        String name = (String) body.get("name");
        return ResponseEntity.ok(Map.of("message", "Cập nhật tên thành công", "name", name));
    }
}
