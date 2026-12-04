package com.truyen24h.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Entity
@Table(name = "mangas")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Manga {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false, unique = true)
    private String slug;

    @Column(columnDefinition = "TEXT")
    private String description;

    private String coverUrl;
    private String author;
    private String artist;
    private String status; // ONGOING, COMPLETED
    private String genres; // Comma separated: Action, Fantasy, Manga, Mystery

    private Long ownerId;

    @Column(nullable = false, columnDefinition = "varchar(255) not null default 'PUBLISHED'")
    @Builder.Default
    private String visibility = "PUBLISHED";

    @Builder.Default
    private Long views = 0L;

    @Builder.Default
    private Double rating = 5.0;

    @OneToMany(mappedBy = "manga", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("chapterNumber ASC")
    @Builder.Default
    private List<Chapter> chapters = new ArrayList<>();

    @OneToMany(mappedBy = "manga", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<MangaCategory> categoryLinks = new ArrayList<>();

    public void replaceCategories(Collection<Category> categories) {
        Set<Long> existingIds = categoryLinks.stream()
                .map(link -> link.getCategory().getId())
                .collect(Collectors.toSet());
        Set<Long> requestedIds = categories.stream()
                .map(Category::getId)
                .collect(Collectors.toSet());
        categoryLinks.removeIf(link -> !requestedIds.contains(link.getCategory().getId()));
        for (Category category : categories) {
            if (!existingIds.contains(category.getId())) {
                categoryLinks.add(MangaCategory.builder()
                        .manga(this)
                        .category(category)
                        .build());
            }
        }
    }

    @Column(nullable = false, updatable = false)
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    @Builder.Default
    private LocalDateTime updatedAt = LocalDateTime.now();

    @PreUpdate
    public void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
