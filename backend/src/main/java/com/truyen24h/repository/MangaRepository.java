package com.truyen24h.repository;

import com.truyen24h.model.Manga;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MangaRepository extends JpaRepository<Manga, Long> {

    Optional<Manga> findBySlug(String slug);

    @Query("SELECT m FROM Manga m WHERE LOWER(m.title) LIKE LOWER(CONCAT('%', :keyword, '%')) OR LOWER(m.genres) LIKE LOWER(CONCAT('%', :keyword, '%'))")
    List<Manga> searchManga(@Param("keyword") String keyword);

    List<Manga> findTop10ByOrderByViewsDesc();

    List<Manga> findTop10ByOrderByUpdatedAtDesc();
}
