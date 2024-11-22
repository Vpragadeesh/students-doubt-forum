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
                new String[]{"DSA", "dsa", "Data structures and algorithms"},
                new String[]{"DBMS", "dbms", "Databases, SQL and normalization"},
                new String[]{"OS", "os", "Operating systems concepts"},
                new String[]{"CN", "cn", "Computer networks and protocols"},
                new String[]{"OOP", "oop", "Object oriented programming"},
                new String[]{"Lab", "lab", "Programming lab practicals"}
        );
        for (String[] triple : tags) {
            Tag tag = new Tag();
            tag.setName(triple[0]);
            tag.setSlug(triple[1]);
            tag.setDescription(triple[2]);
            tagRepository.save(tag);
        }
    }
}
