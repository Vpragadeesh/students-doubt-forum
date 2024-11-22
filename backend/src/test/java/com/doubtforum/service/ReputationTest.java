package com.doubtforum.service;

import com.doubtforum.dto.AnswerResponse;
import com.doubtforum.entity.Answer;
import com.doubtforum.entity.Question;
import com.doubtforum.entity.User;
import com.doubtforum.exception.FieldValidationException;
import com.doubtforum.exception.ForbiddenActionException;
import com.doubtforum.repository.AnswerRepository;
import com.doubtforum.repository.AnswerVoteRepository;
import com.doubtforum.repository.QuestionRepository;
import com.doubtforum.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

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
    private AnswerVoteRepository answerVoteRepository;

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
    void voteSwitchFromDownToUpAdjustsByContribution() {
        User asker = saveUser("asker-voteswitch@test.edu");
        User answerer = saveUser("answerer-voteswitch@test.edu");
        User voter = saveUser("voter-voteswitch@test.edu");
        Question question = saveQuestion(asker);
        Answer answer = saveAnswer(question, answerer, null);

        AnswerResponse down = voteService.voteOnAnswer(answer.getId(), voter.getId(), -1);
        assertEquals(-1, down.upvoteCount());
        assertEquals(-1, down.userVote());
        assertFalse(down.upvotedByMe());
        assertEquals(-2, reputationOf(answerer.getId()));

        AnswerResponse up = voteService.voteOnAnswer(answer.getId(), voter.getId(), 1);
        assertEquals(1, up.upvoteCount());
        assertEquals(1, up.userVote());
        assertTrue(up.upvotedByMe());
        assertEquals(5, reputationOf(answerer.getId()));

        AnswerResponse toggledOff = voteService.voteOnAnswer(answer.getId(), voter.getId(), 1);
        assertEquals(0, toggledOff.upvoteCount());
        assertEquals(null, toggledOff.userVote());
        assertEquals(0, reputationOf(answerer.getId()));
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
    void acceptForeignAnswerReturns400() {
        User asker = saveUser("asker-foreign@test.edu");
        User answerer = saveUser("answerer-foreign@test.edu");
        Question question = saveQuestion(asker);
        Question otherQuestion = saveQuestion(asker);
        Answer foreign = saveAnswer(otherQuestion, answerer, null);

        assertThrows(FieldValidationException.class,
                () -> answerService.acceptAnswer(question.getId(), foreign.getId(), asker.getId()));
        assertEquals(0, reputationOf(answerer.getId()));
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void concurrentAcceptSameAnswerAwardsExactly15() throws Exception {
        User asker = saveUser("asker-conc-same@test.edu");
        User answerer = saveUser("answerer-conc-same@test.edu");
        Question question = saveQuestion(asker);
        Answer answer = saveAnswer(question, answerer, null);

        List<Throwable> errors = runConcurrently(List.of(
                () -> answerService.acceptAnswer(question.getId(), answer.getId(), asker.getId()),
                () -> answerService.acceptAnswer(question.getId(), answer.getId(), asker.getId())));

        assertTrue(errors.isEmpty(), "expected no errors but got " + errors);
        assertEquals(15, reputationOf(answerer.getId()));
        assertEquals(1, answerRepository.findByQuestionId(question.getId()).stream()
                .filter(Answer::isAccepted).count());
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void concurrentAcceptDifferentAnswersLeavesExactlyOneAccepted() throws Exception {
        User asker = saveUser("asker-conc-diff@test.edu");
        User firstAnswerer = saveUser("first-conc-diff@test.edu");
        User secondAnswerer = saveUser("second-conc-diff@test.edu");
        Question question = saveQuestion(asker);
        Answer first = saveAnswer(question, firstAnswerer, null);
        Answer second = saveAnswer(question, secondAnswerer, null);

        List<Throwable> errors = runConcurrently(List.of(
                () -> answerService.acceptAnswer(question.getId(), first.getId(), asker.getId()),
                () -> answerService.acceptAnswer(question.getId(), second.getId(), asker.getId())));

        assertTrue(errors.isEmpty(), "expected no errors but got " + errors);
        assertEquals(1, answerRepository.findByQuestionId(question.getId()).stream()
                .filter(Answer::isAccepted).count());
        assertEquals(15, reputationOf(firstAnswerer.getId()) + reputationOf(secondAnswerer.getId()));
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void concurrentToggleOffOnlyDecrementsOnce() throws Exception {
        User asker = saveUser("asker-conc-off@test.edu");
        User answerer = saveUser("answerer-conc-off@test.edu");
        User voter = saveUser("voter-conc-off@test.edu");
        Question question = saveQuestion(asker);
        Answer answer = saveAnswer(question, answerer, null);
        voteService.toggleUpvote(answer.getId(), voter.getId());
        assertEquals(5, reputationOf(answerer.getId()));

        List<Throwable> errors = runConcurrently(List.of(
                () -> voteService.toggleUpvote(answer.getId(), voter.getId()),
                () -> voteService.toggleUpvote(answer.getId(), voter.getId())));

        assertTrue(errors.isEmpty(), "expected no errors but got " + errors);
        assertEquals(0, answerRepository.findById(answer.getId()).orElseThrow().getUpvoteCount());
        assertEquals(0, reputationOf(answerer.getId()));
        assertFalse(answerVoteRepository.existsByAnswerIdAndUserId(answer.getId(), voter.getId()));
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void concurrentToggleOnOnlyCountsOnce() throws Exception {
        User asker = saveUser("asker-conc-on@test.edu");
        User answerer = saveUser("answerer-conc-on@test.edu");
        User voter = saveUser("voter-conc-on@test.edu");
        Question question = saveQuestion(asker);
        Answer answer = saveAnswer(question, answerer, null);

        List<Throwable> errors = runConcurrently(List.of(
                () -> voteService.toggleUpvote(answer.getId(), voter.getId()),
                () -> voteService.toggleUpvote(answer.getId(), voter.getId())));

        assertEquals(1, errors.size(), "expected exactly one losing toggle to fail, got " + errors);
        assertEquals(1, answerRepository.findById(answer.getId()).orElseThrow().getUpvoteCount());
        assertEquals(5, reputationOf(answerer.getId()));
        assertTrue(answerVoteRepository.existsByAnswerIdAndUserId(answer.getId(), voter.getId()));
    }

    private List<Throwable> runConcurrently(List<Runnable> tasks) throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(tasks.size());
        CountDownLatch ready = new CountDownLatch(tasks.size());
        CountDownLatch go = new CountDownLatch(1);
        List<Future<?>> futures = new ArrayList<>();
        try {
            for (Runnable task : tasks) {
                futures.add(executor.submit(() -> {
                    ready.countDown();
                    try {
                        if (!go.await(30, TimeUnit.SECONDS)) {
                            throw new IllegalStateException("start latch timeout");
                        }
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        throw new IllegalStateException(e);
                    }
                    task.run();
                    return null;
                }));
            }
            if (!ready.await(30, TimeUnit.SECONDS)) {
                throw new IllegalStateException("threads did not get ready");
            }
            go.countDown();
            List<Throwable> errors = new ArrayList<>();
            for (Future<?> future : futures) {
                try {
                    future.get(60, TimeUnit.SECONDS);
                } catch (ExecutionException e) {
                    errors.add(e.getCause());
                }
            }
            return errors;
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void selfAcceptThrowsForbiddenAndReputationUnchanged() {
        User asker = saveUser("asker-selfaccept@test.edu");
        Question question = saveQuestion(asker);
        Answer ownAnswer = saveAnswer(question, asker, null);

        assertThrows(ForbiddenActionException.class,
                () -> answerService.acceptAnswer(question.getId(), ownAnswer.getId(), asker.getId()));
        assertEquals(0, reputationOf(asker.getId()));
        assertFalse(answerRepository.findById(ownAnswer.getId()).orElseThrow().isAccepted());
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
        return answerRepository.saveAndFlush(answer);
    }
}
