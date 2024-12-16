package com.doubtforum.controller;

import com.doubtforum.dto.TagResponse;
import com.doubtforum.service.TagService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/tags")
public class TagController {

    private final TagService tagService;

    public TagController(TagService tagService) {
        this.tagService = tagService;
    }

    @GetMapping
    public List<TagResponse> list(
            @org.springframework.web.bind.annotation.RequestParam(required = false, defaultValue = "popular") String sort) {
        return tagService.listTagsWithCounts(sort);
    }
}
