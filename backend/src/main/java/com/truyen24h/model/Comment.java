package com.truyen24h.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "comments")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Comment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String type; // "chapter" or "series"

    @Column(nullable = false)
    private String typeId; // chapterId or mangaSlug

    @Builder.Default
    private Long parentId = 0L;

    @Column(nullable = false)
    private String username;

    private Long userId;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String content;

    @Builder.Default
    private Integer likes = 0;

    @Column(nullable = false)
    @Builder.Default
    private String status = "VISIBLE";

    @Column(nullable = false, updatable = false)
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();
}
