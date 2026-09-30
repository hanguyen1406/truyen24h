package com.truyen24h.service;

import com.truyen24h.dto.ChapterDto;
import com.truyen24h.dto.ChapterPageDto;
import com.truyen24h.dto.MangaDto;
import com.truyen24h.model.Chapter;
import com.truyen24h.model.ChapterPage;
import com.truyen24h.model.Manga;
import com.truyen24h.repository.ChapterPageRepository;
import com.truyen24h.repository.ChapterRepository;
import com.truyen24h.repository.MangaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@Slf4j
@RequiredArgsConstructor
public class MangaService {

    private final MangaRepository mangaRepository;
    private final ChapterRepository chapterRepository;
    private final ChapterPageRepository chapterPageRepository;

    public List<MangaDto> getAllMangas() {
        return mangaRepository.findAll().stream()
                .map(this::toSummaryDto)
                .collect(Collectors.toList());
    }

    public List<MangaDto> getTopMangas() {
        return mangaRepository.findTop10ByOrderByViewsDesc().stream()
                .map(this::toSummaryDto)
                .collect(Collectors.toList());
    }

    public List<MangaDto> getLatestUpdated() {
        return mangaRepository.findTop10ByOrderByUpdatedAtDesc().stream()
                .map(this::toSummaryDto)
                .collect(Collectors.toList());
    }

    public List<MangaDto> search(String keyword) {
        return mangaRepository.searchManga(keyword).stream()
                .map(this::toSummaryDto)
                .collect(Collectors.toList());
    }

    @Transactional
    public Optional<MangaDto> getMangaBySlug(String slug) {
        return mangaRepository.findBySlug(slug).map(manga -> {
            manga.setViews(manga.getViews() + 1);
            mangaRepository.save(manga);
            return toFullDto(manga);
        });
    }

    public Optional<Chapter> getChapterById(Long chapterId) {
        return chapterRepository.findById(chapterId);
    }

    public List<ChapterPageDto> getPagesForChapter(Long chapterId) {
        return chapterPageRepository.findByChapterIdOrderByPageNumberAsc(chapterId).stream()
                .map(this::toPageDto)
                .collect(Collectors.toList());
    }

    public MangaDto toSummaryDto(Manga m) {
        return MangaDto.builder()
                .id(m.getId())
                .title(m.getTitle())
                .slug(m.getSlug())
                .description(m.getDescription())
                .coverUrl(m.getCoverUrl())
                .author(m.getAuthor())
                .artist(m.getArtist())
                .status(m.getStatus())
                .genres(m.getGenres())
                .views(m.getViews())
                .rating(m.getRating())
                .totalChapters(m.getChapters() != null ? m.getChapters().size() : 0)
                .updatedAt(m.getUpdatedAt())
                .build();
    }

    public MangaDto toFullDto(Manga m) {
        List<ChapterDto> chapterDtos = m.getChapters().stream()
                .map(c -> ChapterDto.builder()
                        .id(c.getId())
                        .chapterNumber(c.getChapterNumber())
                        .title(c.getTitle())
                        .slug(c.getSlug())
                        .totalPages(c.getTotalPages())
                        .createdAt(c.getCreatedAt())
                        .build())
                .collect(Collectors.toList());

        MangaDto dto = toSummaryDto(m);
        dto.setChapters(chapterDtos);
        return dto;
    }

    public ChapterPageDto toPageDto(ChapterPage p) {
        return ChapterPageDto.builder()
                .id(p.getId())
                .pageNumber(p.getPageNumber())
                .scrambledImageUrl("/api/images/page/" + p.getId())
                .origWidth(p.getOrigWidth())
                .origHeight(p.getOrigHeight())
                .scrambledWidth(p.getScrambledWidth())
                .scrambledHeight(p.getScrambledHeight())
                .build();
    }
}
