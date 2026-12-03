package com.truyen24h.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "reading_histories", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"username", "mangaSlug"})
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReadingHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String username;

    @Column(nullable = false)
    private String mangaSlug;

    private String mangaTitle;
    private String coverUrl;
    private String chapterId;
    private String chapterTitle;

    @Builder.Default
    private Double progressPercent = 0.0;

    @Builder.Default
    private Integer scrollPosition = 0;

    @Column(nullable = false)
    @Builder.Default
    private LocalDateTime updatedAt = LocalDateTime.now();

    @PreUpdate
    public void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
