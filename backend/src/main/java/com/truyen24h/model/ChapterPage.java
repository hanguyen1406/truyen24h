package com.truyen24h.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "chapter_pages")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChapterPage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "chapter_id", nullable = false)
    @JsonIgnore
    private Chapter chapter;

    @Column(nullable = false)
    private Integer pageNumber;

    // Storage object path in MinIO
    private String rawStoragePath;

    // Scrambled (encrypted) image object path in MinIO
    @Column(nullable = false)
    private String scrambledStoragePath;

    // Original image dimensions
    @Column(nullable = false)
    private Integer origWidth;

    @Column(nullable = false)
    private Integer origHeight;

    // Scrambled image dimensions (transposed: width = origHeight, height = origWidth)
    @Column(nullable = false)
    private Integer scrambledWidth;

    @Column(nullable = false)
    private Integer scrambledHeight;

    @Column(nullable = false, updatable = false)
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();
}
