package com.doubtforum.dto;

import com.doubtforum.entity.Tag;

public record TagResponse(Long id, String name, String slug, String description, long questionCount) {

    public static TagResponse from(Tag tag) {
        return from(tag, 0);
    }

    public static TagResponse from(Tag tag, long questionCount) {
        return new TagResponse(tag.getId(), tag.getName(), tag.getSlug(), tag.getDescription(), questionCount);
    }
}
