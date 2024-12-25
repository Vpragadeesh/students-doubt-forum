package com.doubtforum.controller;

import com.doubtforum.entity.Answer;
import com.doubtforum.entity.Question;
import com.doubtforum.entity.User;
import com.doubtforum.entity.UserRole;
import com.doubtforum.repository.AnswerRepository;
import com.doubtforum.repository.QuestionRepository;
import com.doubtforum.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:stackoverflowtest;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "app.jwt-secret=test-secret-key-for-doubt-forum-tests-32chars",
        "app.college-email-domain=test.edu"
})
@AutoConfigureMockMvc
class StackOverflowFeaturesTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private QuestionRepository questionRepository;

    @Autowired
    private AnswerRepository answerRepository;

    @Test
    void commentsAppearOnQuestionAndAnswer() throws Exception {
        String asker = registerAndToken("asker-comments@test.edu");
        String commenter = registerAndToken("commenter@test.edu");
        long questionId = createQuestion(asker, "Commentable question", Map.of());

        mockMvc.perform(post("/api/questions/" + questionId + "/comments")
                        .header("Authorization", "Bearer " + commenter)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("bodyMd", "Question comment here"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.bodyMd").value("Question comment here"))
                .andExpect(jsonPath("$.author.role").value("STUDENT"));

        long answerId = createAnswer(commenter, questionId, "Answer to comment on");
        mockMvc.perform(post("/api/answers/" + answerId + "/comments")
                        .header("Authorization", "Bearer " + asker)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("bodyMd", "Answer comment here"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.bodyMd").value("Answer comment here"));

        mockMvc.perform(post("/api/answers/999999/comments")
                        .header("Authorization", "Bearer " + asker)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("bodyMd", "Nowhere"))))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/questions/" + questionId + "/comments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("bodyMd", "Anonymous comment"))))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/questions/" + questionId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.comments[0].bodyMd").value("Question comment here"))
                .andExpect(jsonPath("$.answers[0].comments[0].bodyMd").value("Answer comment here"));
    }

    @Test
    void questionVotingSwitchesAndSelfVoteForbidden() throws Exception {
        String author = registerAndToken("qv-author@test.edu");
        String voter = registerAndToken("qv-voter@test.edu");
        long questionId = createQuestion(author, "Voteable question", Map.of());

        mockMvc.perform(post("/api/questions/" + questionId + "/vote")
                        .header("Authorization", "Bearer " + author)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("value", 1))))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/questions/" + questionId + "/vote")
                        .header("Authorization", "Bearer " + voter)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("value", 1))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.voteScore").value(1))
                .andExpect(jsonPath("$.userVote").value(1))
                .andExpect(jsonPath("$.author.reputation").value(5));

        mockMvc.perform(post("/api/questions/" + questionId + "/vote")
                        .header("Authorization", "Bearer " + voter)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("value", -1))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.voteScore").value(-1))
                .andExpect(jsonPath("$.userVote").value(-1))
                .andExpect(jsonPath("$.author.reputation").value(-2));

        mockMvc.perform(post("/api/questions/" + questionId + "/vote")
                        .header("Authorization", "Bearer " + voter)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("value", 0))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.value").exists());
    }

    @Test
    void answerVotingAndTeacherVerifiedFlag() throws Exception {
        String asker = registerAndToken("asker-verified@test.edu");
        long questionId = createQuestion(asker, "Verified answer question", Map.of());

        User teacher = new User();
        teacher.setName("Prof Teacher");
        teacher.setEmail("prof-verified@test.edu");
        teacher.setPasswordHash("hash");
        teacher.setRole(UserRole.TEACHER);
        teacher = userRepository.saveAndFlush(teacher);

        Question question = questionRepository.findById(questionId).orElseThrow();
        Answer teacherAnswer = new Answer();
        teacherAnswer.setBodyMd("Teacher solution");
        teacherAnswer.setQuestion(question);
        teacherAnswer.setAuthor(teacher);
        teacherAnswer = answerRepository.saveAndFlush(teacherAnswer);

        String voter = registerAndToken("voter-verified@test.edu");
        mockMvc.perform(post("/api/answers/" + teacherAnswer.getId() + "/vote")
                        .header("Authorization", "Bearer " + voter)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("value", -1))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.upvoteCount").value(-1))
                .andExpect(jsonPath("$.userVote").value(-1))
                .andExpect(jsonPath("$.verified").value(true))
                .andExpect(jsonPath("$.author.role").value("TEACHER"));

        long studentAnswerId = createAnswer(asker, questionId, "Student attempt (self answer not accepted here)");
        // asker is not the teacher; their answer must not be verified.
        mockMvc.perform(get("/api/questions/" + questionId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answers[?(@.id == " + studentAnswerId + ")].verified").value(hasItem(false)));
    }

    @Test
    void bookmarkToggleAndMyBookmarks() throws Exception {
        String owner = registerAndToken("bookmark-owner@test.edu");
        long questionId = createQuestion(owner, "Bookmarkable question", Map.of());

        mockMvc.perform(post("/api/questions/" + questionId + "/bookmark"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/questions/" + questionId + "/bookmark")
                        .header("Authorization", "Bearer " + owner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bookmarked").value(true));

        mockMvc.perform(get("/api/users/me/bookmarks")
                        .header("Authorization", "Bearer " + owner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value((int) questionId))
                .andExpect(jsonPath("$.content[0].bookmarked").value(true));

        mockMvc.perform(post("/api/questions/" + questionId + "/bookmark")
                        .header("Authorization", "Bearer " + owner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bookmarked").value(false));

        mockMvc.perform(get("/api/users/me/bookmarks")
                        .header("Authorization", "Bearer " + owner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void usersListWithPageSizeOneReturnsTotalFromCountQuery() throws Exception {
        registerAndToken("countuser@test.edu");

        // Content size == page size forces the count query to run; this pins
        // the explicit countQuery in UserRepository.searchUsers.
        mockMvc.perform(get("/api/users").param("q", "countuser").param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].name").value("countuser"));
    }

    @Test
    void userProfileShowsStatsAndBadges() throws Exception {
        String asker = registerAndToken("profile-asker@test.edu");
        String solver = registerAndToken("profile-solver@test.edu");
        MvcResult solverResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", "profile-solver@test.edu", "password", "password123"))))
                .andExpect(status().isOk())
                .andReturn();
        long solverId = objectMapper.readTree(solverResult.getResponse().getContentAsString())
                .get("user").get("id").asLong();

        long questionId = createQuestion(asker, "Profile badge question", Map.of());
        long answerId = createAnswer(solver, questionId, "Badge earning answer");
        mockMvc.perform(patch("/api/questions/" + questionId + "/accept/" + answerId)
                        .header("Authorization", "Bearer " + asker))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/users/" + solverId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("profile-solver"))
                .andExpect(jsonPath("$.role").value("STUDENT"))
                .andExpect(jsonPath("$.reputation").value(15))
                .andExpect(jsonPath("$.answerCount").value(1))
                .andExpect(jsonPath("$.acceptedCount").value(1))
                .andExpect(jsonPath("$.badges").value(hasItem("Problem Solver")))
                .andExpect(jsonPath("$.badges").value(hasItem("Helper")))
                .andExpect(jsonPath("$.email").doesNotExist());

        mockMvc.perform(get("/api/users").param("q", "profile-solver"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].name").value("profile-solver"));
    }

    @Test
    void feedSortVotesUnansweredAndCourseFilter() throws Exception {
        String author = registerAndToken("feed-author@test.edu");
        String voter = registerAndToken("feed-voter@test.edu");

        long plainId = createQuestion(author, "Sortcheck plain question",
                Map.of("courseCode", "CS301", "semester", "Sem 5"));
        long votedId = createQuestion(author, "Sortcheck voted question",
                Map.of("courseCode", "CS301", "semester", "Sem 5"));

        mockMvc.perform(post("/api/questions/" + votedId + "/vote")
                        .header("Authorization", "Bearer " + voter)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("value", 1))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/questions").param("q", "Sortcheck").param("sort", "votes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value((int) votedId));

        // plain has an answer now? No: votedId gets the answer, plain stays unanswered.
        createAnswer(voter, votedId, "Answer on voted question");
        mockMvc.perform(get("/api/questions").param("q", "Sortcheck").param("unanswered", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value((int) plainId));

        mockMvc.perform(get("/api/questions").param("course", "cs301").param("q", "Sortcheck plain"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].courseCode").value("CS301"))
                .andExpect(jsonPath("$.content[0].semester").value("Sem 5"));
    }

    @Test
    void searchOperatorsFilterFeed() throws Exception {
        String author = registerAndToken("op-author@test.edu");
        String voter = registerAndToken("op-voter@test.edu");
        long alphaId = createQuestion(author, "Opcheck alpha question", Map.of());
        long betaId = createQuestion(author, "Opcheck beta question", Map.of());
        long answerId = createAnswer(voter, alphaId, "Opcheck accepted answer");
        mockMvc.perform(post("/api/questions/" + alphaId + "/vote")
                        .header("Authorization", "Bearer " + voter)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("value", 1))))
                .andExpect(status().isOk());
        mockMvc.perform(patch("/api/questions/" + alphaId + "/accept/" + answerId)
                        .header("Authorization", "Bearer " + author))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/questions").param("q", "Opcheck tag:dsa"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2));

        mockMvc.perform(get("/api/questions").param("q", "Opcheck score:>=1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value((int) alphaId));

        mockMvc.perform(get("/api/questions").param("q", "Opcheck answers:0"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value((int) betaId));

        mockMvc.perform(get("/api/questions").param("q", "Opcheck isaccepted:yes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value((int) alphaId));
    }

    @Test
    void tagsSortNameAndActivityCounts() throws Exception {
        String token = registerAndToken("tagactivity@test.edu");
        createQuestion(token, "Activity tag question", Map.of("tags", List.of("activity-tag")));

        mockMvc.perform(get("/api/tags").param("sort", "name"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("CN"));

        mockMvc.perform(get("/api/tags"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.slug == 'activity-tag')].questionsToday")
                        .value(hasItem(org.hamcrest.Matchers.greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$[?(@.slug == 'activity-tag')].questionsThisWeek")
                        .value(hasItem(org.hamcrest.Matchers.greaterThanOrEqualTo(1))));
    }

    @Test
    void usersRoleFilterAndTopTags() throws Exception {
        String token = registerAndToken("rolefilter@test.edu");
        createQuestion(token, "Role filter tagged question", Map.of());
        MvcResult login = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", "rolefilter@test.edu", "password", "password123"))))
                .andExpect(status().isOk())
                .andReturn();
        long userId = objectMapper.readTree(login.getResponse().getContentAsString())
                .get("user").get("id").asLong();

        mockMvc.perform(get("/api/users").param("role", "TEACHER").param("size", "100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].role")
                        .value(org.hamcrest.Matchers.everyItem(org.hamcrest.Matchers.equalTo("TEACHER"))));

        mockMvc.perform(get("/api/users/" + userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.topTags[0].slug").value("dsa"));
    }

    @Test
    void filterPanelParamsFeed() throws Exception {
        String author = registerAndToken("filter-panel@test.edu");
        long withAnswer = createQuestion(author, "Filterpanel answered question", Map.of());
        long unanswered = createQuestion(author, "Filterpanel unanswered question", Map.of());
        createAnswer(author, withAnswer, "Self answer for filter demo");

        mockMvc.perform(get("/api/questions")
                        .param("q", "Filterpanel")
                        .param("answersMin", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value((int) withAnswer));

        mockMvc.perform(get("/api/questions")
                        .param("q", "Filterpanel")
                        .param("answersMax", "0"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value((int) unanswered));
    }

    private long createQuestion(String token, String title, Map<String, Object> extra) throws Exception {
        Map<String, Object> payload = new java.util.LinkedHashMap<>(Map.of(
                "title", title,
                "bodyMd", "body for " + title,
                "tags", List.of("dsa")));
        payload.putAll(extra);
        MvcResult result = mockMvc.perform(post("/api/questions")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(payload)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }

    private long createAnswer(String token, long questionId, String body) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/questions/" + questionId + "/answers")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("bodyMd", body))))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }

    private String registerAndToken(String email) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "name", email.substring(0, email.indexOf('@')),
                                "email", email,
                                "password", "password123"))))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("token").asText();
    }

    private String json(Object value) throws Exception {
        return objectMapper.writeValueAsString(value);
    }
}
