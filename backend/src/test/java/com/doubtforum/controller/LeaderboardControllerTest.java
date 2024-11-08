package com.doubtforum.controller;

import com.doubtforum.entity.Answer;
import com.doubtforum.entity.Question;
import com.doubtforum.entity.User;
import com.doubtforum.repository.AnswerRepository;
import com.doubtforum.repository.QuestionRepository;
import com.doubtforum.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:leaderboardtest;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "app.jwt-secret=test-secret-key-for-doubt-forum-tests-32chars",
        "app.college-email-domain=test.edu"
})
@AutoConfigureMockMvc
@Transactional
class LeaderboardControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private QuestionRepository questionRepository;

    @Autowired
    private AnswerRepository answerRepository;

    @PersistenceContext
    private EntityManager entityManager;

    @Test
    void leaderboardOrdersByReputationWithRanksAndAcceptedCounts() throws Exception {
        User top = saveUser("top@test.edu", "Top Student");
        User mid = saveUser("mid@test.edu", "Mid Student");
        User low = saveUser("low@test.edu", "Low Student");
        userRepository.adjustReputation(top.getId(), 30);
        userRepository.adjustReputation(mid.getId(), 20);
        userRepository.adjustReputation(low.getId(), 10);

        Question question = saveQuestion(low);
        Answer accepted = new Answer();
        accepted.setBodyMd("Accepted answer");
        accepted.setQuestion(question);
        accepted.setAuthor(top);
        accepted.setAccepted(true);
        answerRepository.saveAndFlush(accepted);
        // Bulk JPQL updates bypass the persistence context; clear it so the
        // controller reads the updated reputation values from the database.
        entityManager.flush();
        entityManager.clear();

        mockMvc.perform(get("/api/leaderboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].rank").value(1))
                .andExpect(jsonPath("$[0].name").value("Top Student"))
                .andExpect(jsonPath("$[0].reputation").value(30))
                .andExpect(jsonPath("$[0].acceptedAnswerCount").value(1))
                .andExpect(jsonPath("$[1].rank").value(2))
                .andExpect(jsonPath("$[1].name").value("Mid Student"))
                .andExpect(jsonPath("$[1].reputation").value(20))
                .andExpect(jsonPath("$[1].acceptedAnswerCount").value(0))
                .andExpect(jsonPath("$[2].rank").value(3))
                .andExpect(jsonPath("$[2].name").value("Low Student"))
                .andExpect(jsonPath("$[2].reputation").value(10));
    }

    @Test
    void leaderboardLimitIsRespected() throws Exception {
        User first = saveUser("limit1@test.edu", "Limit One");
        User second = saveUser("limit2@test.edu", "Limit Two");
        userRepository.adjustReputation(first.getId(), 2);
        userRepository.adjustReputation(second.getId(), 1);

        mockMvc.perform(get("/api/leaderboard").param("limit", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void leaderboardLimitOver100IsCappedWithoutError() throws Exception {
        mockMvc.perform(get("/api/leaderboard").param("limit", "500"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(
                        org.hamcrest.Matchers.lessThanOrEqualTo(100)));
    }

    private User saveUser(String email, String name) {
        User user = new User();
        user.setName(name);
        user.setEmail(email);
        user.setPasswordHash("hash");
        return userRepository.saveAndFlush(user);
    }

    private Question saveQuestion(User author) {
        Question question = new Question();
        question.setTitle("Leaderboard question");
        question.setBodyMd("question body");
        question.setAuthor(author);
        return questionRepository.saveAndFlush(question);
    }
}
