package com.doubtforum.dto;

import com.doubtforum.entity.Tag;

public record TagResponse(Long id, String name, String slug, String description, long questionCount,
                          long questionsToday, long questionsThisWeek, long questionsThisMonth,
                          long questionsThisYear) {

    public static TagResponse from(Tag tag) {
        return from(tag, 0);
    }

    public static TagResponse from(Tag tag, long questionCount) {
        return new TagResponse(tag.getId(), tag.getName(), tag.getSlug(), tag.getDescription(),
                questionCount, 0, 0, 0, 0);
    }

    public static TagResponse withActivity(Tag tag, long questionCount, long today,
                                           long thisWeek, long thisMonth, long thisYear) {
        return new TagResponse(tag.getId(), tag.getName(), tag.getSlug(), tag.getDescription(),
                questionCount, today, thisWeek, thisMonth, thisYear);
    }
}
