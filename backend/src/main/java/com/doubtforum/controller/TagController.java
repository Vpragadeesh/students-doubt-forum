package com.doubtforum.controller;

import com.doubtforum.dto.TagResponse;
import com.doubtforum.repository.TagRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/tags")
public class TagController {

    private final TagRepository tagRepository;

    public TagController(TagRepository tagRepository) {
        this.tagRepository = tagRepository;
    }

    @GetMapping
    public List<TagResponse> list() {
        return tagRepository.findAllByOrderByNameAsc().stream()
                .map(TagResponse::from)
                .toList();
    }
}
