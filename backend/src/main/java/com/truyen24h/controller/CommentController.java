package com.truyen24h.controller;

import com.truyen24h.model.Comment;
import com.truyen24h.repository.CommentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@RestController
@RequestMapping({"/api/comment", "/api/comments"})
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class CommentController {

    private final CommentRepository commentRepository;

    @GetMapping({"", "/list"})
    public ResponseEntity<?> getComments(
            @RequestParam(required = false, defaultValue = "chapter") String type,
            @RequestParam(required = false, name = "typeId") String typeIdParam,
            @RequestParam(required = false, name = "type_id") String typeIdSnake,
            @RequestParam(required = false, defaultValue = "1") int page,
            @RequestParam(required = false, defaultValue = "10") int limit
    ) {
        String typeId = typeIdParam != null ? typeIdParam : (typeIdSnake != null ? typeIdSnake : "");
        List<Comment> list;
        if (!typeId.isEmpty()) {
            list = commentRepository.findByTypeAndTypeIdOrderByCreatedAtDesc(type, typeId);
        } else {
            list = commentRepository.findTop20ByOrderByCreatedAtDesc();
        }

        List<Map<String, Object>> commentDtos = list.stream().map(this::mapCommentToDto).toList();

        Map<String, Object> result = new HashMap<>();
        Map<String, Object> commentsData = new HashMap<>();
        commentsData.put("current_page", page);
        commentsData.put("data", commentDtos);
        commentsData.put("from", 1);
        commentsData.put("to", commentDtos.size());
        commentsData.put("last_page", 1);
        commentsData.put("total", commentDtos.size());
        commentsData.put("per_page", limit);

        result.put("comments", commentsData);
        result.put("data", commentDtos);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/recent")
    public ResponseEntity<?> getRecentComments() {
        List<Comment> recent = commentRepository.findTop20ByOrderByCreatedAtDesc();
        List<Map<String, Object>> commentDtos = recent.stream().map(this::mapCommentToDto).toList();
        Map<String, Object> resp = new HashMap<>();
        resp.put("comments", commentDtos);
        resp.put("data", commentDtos);
        return ResponseEntity.ok(resp);
    }

    @PostMapping({"", "/store"})
    public ResponseEntity<?> storeComment(@RequestBody Map<String, Object> body) {
        String content = (String) body.get("content");
        String type = (String) body.getOrDefault("type", "chapter");
        String typeId = (String) body.getOrDefault("typeId", body.getOrDefault("type_id", ""));
        String username = (String) body.getOrDefault("username", "Độc Giả Ẩn Danh");

        if (content == null || content.trim().isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("message", "Nội dung bình luận không được rỗng"));
        }

        Comment comment = Comment.builder()
                .type(type)
                .typeId(typeId)
                .username(username)
                .content(content.trim())
                .likes(0)
                .createdAt(LocalDateTime.now())
                .build();

        commentRepository.save(comment);

        return ResponseEntity.ok(mapCommentToDto(comment));
    }

    @PostMapping("/update")
    public ResponseEntity<?> updateComment(@RequestBody Map<String, Object> body) {
        Long id = Long.valueOf(body.get("id").toString());
        String content = (String) body.get("content");
        return commentRepository.findById(id).map(comment -> {
            comment.setContent(content);
            commentRepository.save(comment);
            return ResponseEntity.ok(mapCommentToDto(comment));
        }).orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/delete")
    public ResponseEntity<?> deleteComment(@RequestBody Map<String, Object> body) {
        Long id = Long.valueOf(body.get("id").toString());
        commentRepository.deleteById(id);
        return ResponseEntity.ok(Map.of("success", true, "message", "Bình luận đã được xóa"));
    }

    @PostMapping("/{id}/like")
    public ResponseEntity<?> likeComment(@PathVariable Long id) {
        return commentRepository.findById(id).map(c -> {
            c.setLikes(c.getLikes() + 1);
            commentRepository.save(c);
            return ResponseEntity.ok(mapCommentToDto(c));
        }).orElse(ResponseEntity.notFound().build());
    }

    private Map<String, Object> mapCommentToDto(Comment c) {
        Map<String, Object> m = new HashMap<>();
        m.put("id", c.getId());
        m.put("content", c.getContent());
        m.put("created_at", c.getCreatedAt().format(DateTimeFormatter.ISO_DATE_TIME));
        m.put("parent_id", 0);
        m.put("reply_count", 0);
        m.put("replies", List.of());
        m.put("commentable_type", c.getType());

        Map<String, Object> user = new HashMap<>();
        user.put("id", Math.abs(c.getUsername().hashCode() % 1000) + 1);
        user.put("name", c.getUsername());
        user.put("display_roles", c.getUsername().equalsIgnoreCase("admin") ? List.of("Quản trị viên") : List.of("Thành viên"));
        user.put("avatar_path", null);
        m.put("user", user);

        Map<String, Object> commentable = new HashMap<>();
        commentable.put("id", c.getTypeId());
        commentable.put("uuid", c.getTypeId());
        commentable.put("type", c.getType());
        commentable.put("title", "Chương " + c.getTypeId());
        commentable.put("series", Map.of("uuid", "series-" + c.getTypeId(), "title", "Truyện Tranh"));
        m.put("commentable", commentable);

        return m;
    }
}
