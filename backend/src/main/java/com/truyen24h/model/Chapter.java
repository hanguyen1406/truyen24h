package com.truyen24h.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "chapters", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"manga_id", "chapter_number"})
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Chapter {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "manga_id", nullable = false)
    @JsonIgnore
    private Manga manga;

    @Column(name = "chapter_number", nullable = false)
    private Double chapterNumber;

    private String title;

    @Column(nullable = false)
    private String slug;

    @Column
    private Long matrixSeed;

    @Column(name = "ciphertext_path")
    private String ciphertextPath;

    @Column(nullable = false)
    @Builder.Default
    private Integer cipherVersion = 1;

    @Column(nullable = false)
    @Builder.Default
    private String status = "DRAFT";

    @Builder.Default
    private LocalDateTime publishedAt = null;

    @Builder.Default
    private Long contentLength = 0L;

    @Builder.Default
    private Integer totalPages = 0;

    @OneToMany(mappedBy = "chapter", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("pageNumber ASC")
    @Builder.Default
    private List<ChapterPage> pages = new ArrayList<>();

    @Column(nullable = false, updatable = false)
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();
}
