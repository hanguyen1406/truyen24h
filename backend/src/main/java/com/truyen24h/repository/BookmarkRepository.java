package com.truyen24h.repository;

import com.truyen24h.model.Bookmark;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BookmarkRepository extends JpaRepository<Bookmark, Long> {
    List<Bookmark> findByUserIdOrderByCreatedAtDesc(Long userId);
    Optional<Bookmark> findByUserIdAndMangaId(Long userId, Long mangaId);
    boolean existsByUserIdAndMangaId(Long userId, Long mangaId);
    void deleteByUserIdAndMangaId(Long userId, Long mangaId);
    void deleteAllByUserId(Long userId);
}
