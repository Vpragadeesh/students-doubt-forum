package com.doubtforum.service;

import com.doubtforum.dto.TagResponse;
import com.doubtforum.entity.Tag;
import com.doubtforum.repository.QuestionRepository;
import com.doubtforum.repository.TagRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class TagService {

    private final TagRepository tagRepository;
    private final QuestionRepository questionRepository;

    public TagService(TagRepository tagRepository, QuestionRepository questionRepository) {
        this.tagRepository = tagRepository;
        this.questionRepository = questionRepository;
    }

    @Transactional(readOnly = true)
    public List<TagResponse> listTagsWithCounts() {
        return listTagsWithCounts("popular");
    }

    @Transactional(readOnly = true)
    public List<TagResponse> listTagsWithCounts(String sort) {
        java.time.Instant now = java.time.Instant.now();
        java.time.Instant startOfToday = java.time.LocalDate.now(java.time.ZoneOffset.UTC)
                .atStartOfDay(java.time.ZoneOffset.UTC).toInstant();
        java.time.Instant weekAgo = now.minus(7, java.time.temporal.ChronoUnit.DAYS);
        java.time.Instant monthAgo = now.minus(30, java.time.temporal.ChronoUnit.DAYS);
        java.time.Instant yearAgo = now.minus(365, java.time.temporal.ChronoUnit.DAYS);
        var stream = tagRepository.findAllByOrderByNameAsc().stream()
                .map(tag -> TagResponse.withActivity(tag,
                        questionRepository.countByTagId(tag.getId()),
                        questionRepository.countByTagIdSince(tag.getId(), startOfToday),
                        questionRepository.countByTagIdSince(tag.getId(), weekAgo),
                        questionRepository.countByTagIdSince(tag.getId(), monthAgo),
                        questionRepository.countByTagIdSince(tag.getId(), yearAgo)));
        if ("name".equals(sort)) {
            return stream.toList();
        }
        if ("new".equals(sort)) {
            return stream.sorted(java.util.Comparator.comparing(TagResponse::id).reversed()).toList();
        }
        return stream.sorted(java.util.Comparator.comparingLong(TagResponse::questionCount).reversed()
                .thenComparing(TagResponse::name)).toList();
    }

    @Transactional
    public List<Tag> getOrCreateByNames(List<String> names) {
        if (names == null) {
            return List.of();
        }
        Map<String, Tag> bySlug = new LinkedHashMap<>();
        Map<String, String> displayNameBySlug = new LinkedHashMap<>();
        for (String raw : names) {
            if (raw == null) {
                continue;
            }
            String display = raw.trim();
            String slug = slugify(display);
            if (slug.isEmpty()) {
                continue;
            }
            bySlug.putIfAbsent(slug, null);
            displayNameBySlug.putIfAbsent(slug, display);
        }
        if (bySlug.isEmpty()) {
            return List.of();
        }
        Map<String, Tag> existing = new LinkedHashMap<>();
        for (Tag tag : tagRepository.findBySlugIn(bySlug.keySet())) {
            existing.put(tag.getSlug(), tag);
        }
        List<Tag> result = new ArrayList<>();
        for (Map.Entry<String, String> entry : displayNameBySlug.entrySet()) {
            Tag tag = existing.get(entry.getKey());
            if (tag == null) {
                tag = new Tag();
                tag.setSlug(entry.getKey());
                tag.setName(entry.getValue());
                tag = tagRepository.save(tag);
            }
            result.add(tag);
        }
        return result;
    }

    static String slugify(String value) {
        String slug = value.trim().toLowerCase(Locale.ROOT)
                .replaceAll("\\s+", "-")
                .replaceAll("[^a-z0-9-]", "")
                .replaceAll("-+", "-")
                .replaceAll("^-|-$", "");
        return slug;
    }
}
