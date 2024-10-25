package com.doubtforum.repository;

import com.doubtforum.entity.Answer;
import com.doubtforum.entity.AnswerVote;
import com.doubtforum.entity.Question;
import com.doubtforum.entity.Tag;
import com.doubtforum.entity.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.TestPropertySource;

import static org.junit.jupiter.api.Assertions.assertThrows;

@DataJpaTest
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:constrainttest;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class ConstraintTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TagRepository tagRepository;

    @Autowired
    private QuestionRepository questionRepository;

    @Autowired
    private AnswerRepository answerRepository;

    @Autowired
    private AnswerVoteRepository answerVoteRepository;

    @Test
    void duplicateVoteBySameUserOnSameAnswerThrows() {
        User author = saveUser("author@college.edu");
        User voter = saveUser("voter@college.edu");
        Question question = saveQuestion(author);
        Answer answer = new Answer();
        answer.setBodyMd("Use BST inorder traversal");
        answer.setQuestion(question);
        answer.setAuthor(author);
        answer = answerRepository.saveAndFlush(answer);

        AnswerVote first = new AnswerVote();
        first.setAnswer(answer);
        first.setUser(voter);
        answerVoteRepository.saveAndFlush(first);

        AnswerVote duplicate = new AnswerVote();
        duplicate.setAnswer(answer);
        duplicate.setUser(voter);
        assertThrows(DataIntegrityViolationException.class,
                () -> answerVoteRepository.saveAndFlush(duplicate));
    }

    @Test
    void duplicateUserEmailThrows() {
        saveUser("same@college.edu");
        User duplicate = new User();
        duplicate.setName("Second");
        duplicate.setEmail("same@college.edu");
        duplicate.setPasswordHash("hash2");
        assertThrows(DataIntegrityViolationException.class,
                () -> userRepository.saveAndFlush(duplicate));
    }

    @Test
    void duplicateTagSlugThrows() {
        Tag first = new Tag();
        first.setName("DSA");
        first.setSlug("dsa");
        tagRepository.saveAndFlush(first);

        Tag duplicate = new Tag();
        duplicate.setName("Data Structures");
        duplicate.setSlug("dsa");
        assertThrows(DataIntegrityViolationException.class,
                () -> tagRepository.saveAndFlush(duplicate));
    }

    private User saveUser(String email) {
        User user = new User();
        user.setName(email.substring(0, email.indexOf('@')));
        user.setEmail(email);
        user.setPasswordHash("hash");
        return userRepository.saveAndFlush(user);
    }

    private Question saveQuestion(User author) {
        Question question = new Question();
        question.setTitle("How to traverse BST?");
        question.setBodyMd("Need inorder code in Java");
        question.setAuthor(author);
        return questionRepository.saveAndFlush(question);
    }
}
