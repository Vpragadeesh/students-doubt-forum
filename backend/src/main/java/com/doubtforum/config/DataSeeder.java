package com.doubtforum.config;

import com.doubtforum.entity.Tag;
import com.doubtforum.repository.TagRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class DataSeeder implements CommandLineRunner {

    private final TagRepository tagRepository;

    public DataSeeder(TagRepository tagRepository) {
        this.tagRepository = tagRepository;
    }

    @Override
    public void run(String... args) {
        if (tagRepository.count() > 0) {
            return;
        }
        List<String[]> tags = List.of(
                new String[]{"DSA", "dsa"},
                new String[]{"DBMS", "dbms"},
                new String[]{"OS", "os"},
                new String[]{"CN", "cn"},
                new String[]{"OOP", "oop"},
                new String[]{"Lab", "lab"}
        );
        for (String[] pair : tags) {
            Tag tag = new Tag();
            tag.setName(pair[0]);
            tag.setSlug(pair[1]);
            tagRepository.save(tag);
        }
    }
}
