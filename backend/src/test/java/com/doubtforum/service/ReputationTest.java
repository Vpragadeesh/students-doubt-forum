package com.doubtforum.service;

import com.doubtforum.dto.AnswerResponse;
import com.doubtforum.entity.Answer;
import com.doubtforum.entity.Question;
import com.doubtforum.entity.User;
import com.doubtforum.exception.FieldValidationException;
import com.doubtforum.exception.ForbiddenActionException;
import com.doubtforum.repository.AnswerRepository;
import com.doubtforum.repository.QuestionRepository;
import com.doubtforum.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:reputationtest;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "app.jwt-secret=test-secret-key-for-doubt-forum-tests-32chars",
        "app.college-email-domain=test.edu"
})
@AutoConfigureMockMvc
@Transactional
class ReputationTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private QuestionRepository questionRepository;

    @Autowired
    private AnswerRepository answerRepository;

    @Autowired
    private VoteService voteService;

    @Autowired
    private AnswerService answerService;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void upvoteIncreasesCountAndReputationThenToggleOffReverts() {
        User asker = saveUser("asker-upvote@test.edu");
        User answerer = saveUser("answerer-upvote@test.edu");
        User voter = saveUser("voter-upvote@test.edu");
        Question question = saveQuestion(asker);
        Answer answer = saveAnswer(question, answerer, null);

        AnswerResponse afterUpvote = voteService.toggleUpvote(answer.getId(), voter.getId());
        assertEquals(1, afterUpvote.upvoteCount());
        assertTrue(afterUpvote.upvotedByMe());
        assertEquals(5, reputationOf(answerer.getId()));
        assertEquals(1, answerRepository.findById(answer.getId()).orElseThrow().getUpvoteCount());

        AnswerResponse afterToggleOff = voteService.toggleUpvote(answer.getId(), voter.getId());
        assertEquals(0, afterToggleOff.upvoteCount());
        assertFalse(afterToggleOff.upvotedByMe());
        assertEquals(0, reputationOf(answerer.getId()));
        assertEquals(0, answerRepository.findById(answer.getId()).orElseThrow().getUpvoteCount());
    }

    @Test
    void selfUpvoteThrowsForbiddenAndReputationUnchanged() {
        User asker = saveUser("asker-self@test.edu");
        User answerer = saveUser("answerer-self@test.edu");
        Question question = saveQuestion(asker);
        Answer answer = saveAnswer(question, answerer, null);

        assertThrows(ForbiddenActionException.class,
                () -> voteService.toggleUpvote(answer.getId(), answerer.getId()));
        assertEquals(0, reputationOf(answerer.getId()));
    }

    @Test
    void acceptAwards15AndSwitchingMovesPoints() {
        User asker = saveUser("asker-accept@test.edu");
        User firstAnswerer = saveUser("first-accept@test.edu");
        User secondAnswerer = saveUser("second-accept@test.edu");
        Question question = saveQuestion(asker);
        Answer first = saveAnswer(question, firstAnswerer, null);
        Answer second = saveAnswer(question, secondAnswerer, null);

        AnswerResponse accepted = answerService.acceptAnswer(question.getId(), first.getId(), asker.getId());
        assertTrue(accepted.isAccepted());
        assertEquals(15, reputationOf(firstAnswerer.getId()));

        AnswerResponse switched = answerService.acceptAnswer(question.getId(), second.getId(), asker.getId());
        assertTrue(switched.isAccepted());
        assertEquals(0, reputationOf(firstAnswerer.getId()));
        assertEquals(15, reputationOf(secondAnswerer.getId()));
        assertFalse(answerRepository.findById(first.getId()).orElseThrow().isAccepted());
        assertTrue(answerRepository.findById(second.getId()).orElseThrow().isAccepted());
    }

    @Test
    void reacceptSameAnswerIsNoOp() {
        User asker = saveUser("asker-reaccept@test.edu");
        User answerer = saveUser("answerer-reaccept@test.edu");
        Question question = saveQuestion(asker);
        Answer answer = saveAnswer(question, answerer, null);

        answerService.acceptAnswer(question.getId(), answer.getId(), asker.getId());
        answerService.acceptAnswer(question.getId(), answer.getId(), asker.getId());
        assertEquals(15, reputationOf(answerer.getId()));
    }

    @Test
    void nonAuthorAcceptThrowsForbidden() {
        User asker = saveUser("asker-nonauthor@test.edu");
        User answerer = saveUser("answerer-nonauthor@test.edu");
        User outsider = saveUser("outsider-nonauthor@test.edu");
        Question question = saveQuestion(asker);
        Answer answer = saveAnswer(question, answerer, null);

        assertThrows(ForbiddenActionException.class,
                () -> answerService.acceptAnswer(question.getId(), answer.getId(), outsider.getId()));
        assertEquals(0, reputationOf(answerer.getId()));
    }

    @Test
    void acceptNestedAnswerReturns400() {
        User asker = saveUser("asker-nested@test.edu");
        User answerer = saveUser("answerer-nested@test.edu");
        Question question = saveQuestion(asker);
        Answer top = saveAnswer(question, answerer, null);
        Answer nested = saveAnswer(question, asker, top);

        assertThrows(FieldValidationException.class,
                () -> answerService.acceptAnswer(question.getId(), nested.getId(), asker.getId()));
        assertEquals(0, reputationOf(answerer.getId()));
    }

    @Test
    void anonymousUpvoteReturns401() throws Exception {
        User asker = saveUser("asker-anon@test.edu");
        User answerer = saveUser("answerer-anon@test.edu");
        Question question = saveQuestion(asker);
        Answer answer = saveAnswer(question, answerer, null);

        mockMvc.perform(post("/api/answers/" + answer.getId() + "/upvote"))
                .andExpect(status().isUnauthorized());
    }

    private int reputationOf(Long userId) {
        return userRepository.findById(userId).orElseThrow().getReputation();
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
        question.setTitle("Reputation question");
        question.setBodyMd("question body");
        question.setAuthor(author);
        return questionRepository.saveAndFlush(question);
    }

    private Answer saveAnswer(Question question, User author, Answer parent) {
        Answer answer = new Answer();
        answer.setBodyMd("answer body");
        answer.setQuestion(question);
        answer.setAuthor(author);
        answer.setParentAnswer(parent);
        return answerRepository.saveAndFlush(answer);
    }
}
