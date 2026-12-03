package com.truyen24h.repository;

import com.truyen24h.model.Bookmark;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BookmarkRepository extends JpaRepository<Bookmark, Long> {
    List<Bookmark> findByUsernameOrderByCreatedAtDesc(String username);
    Optional<Bookmark> findByUsernameAndMangaSlug(String username, String mangaSlug);
    boolean existsByUsernameAndMangaSlug(String username, String mangaSlug);
    void deleteByUsernameAndMangaSlug(String username, String mangaSlug);
    void deleteAllByUsername(String username);
}
