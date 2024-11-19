package com.doubtforum.controller;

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

import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:answertest;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "app.jwt-secret=test-secret-key-for-doubt-forum-tests-32chars",
        "app.college-email-domain=test.edu"
})
@AutoConfigureMockMvc
class AnswerControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void answerAppearsInDetailTree() throws Exception {
        String asker = registerAndToken("asker-a@test.edu");
        String answerer = registerAndToken("answerer-a@test.edu");
        long questionId = createQuestion(asker, "Tree question alpha");

        mockMvc.perform(post("/api/questions/" + questionId + "/answers")
                        .header("Authorization", "Bearer " + answerer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("bodyMd", "Use inorder traversal"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.bodyMd").value("Use inorder traversal"))
                .andExpect(jsonPath("$.author.email").doesNotExist())
                .andExpect(jsonPath("$.questionId").value((int) questionId))
                .andExpect(jsonPath("$.parentAnswerId").value(nullValue()))
                .andExpect(jsonPath("$.upvoteCount").value(0))
                .andExpect(jsonPath("$.isAccepted").value(false))
                .andExpect(jsonPath("$.replies").isEmpty());

        mockMvc.perform(get("/api/questions/" + questionId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answerCount").value(1))
                .andExpect(jsonPath("$.answers.length()").value(1))
                .andExpect(jsonPath("$.answers[0].bodyMd").value("Use inorder traversal"))
                .andExpect(jsonPath("$.answers[0].author.email").doesNotExist())
                .andExpect(jsonPath("$.author.email").doesNotExist())
                .andExpect(jsonPath("$.answers[0].upvotedByMe").value(false));
    }

    @Test
    void replyNestsUnderTopLevelAnswer() throws Exception {
        String asker = registerAndToken("asker-b@test.edu");
        String answerer = registerAndToken("answerer-b@test.edu");
        long questionId = createQuestion(asker, "Nested question beta");

        long topId = createAnswer(answerer, questionId, "Top level solution", null);

        mockMvc.perform(post("/api/questions/" + questionId + "/answers")
                        .header("Authorization", "Bearer " + asker)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "bodyMd", "Thanks, this follow-up helped",
                                "parentAnswerId", topId))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.parentAnswerId").value((int) topId));

        mockMvc.perform(get("/api/questions/" + questionId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answerCount").value(2))
                .andExpect(jsonPath("$.answers.length()").value(1))
                .andExpect(jsonPath("$.answers[0].replies.length()").value(1))
                .andExpect(jsonPath("$.answers[0].replies[0].bodyMd")
                        .value("Thanks, this follow-up helped"));
    }

    @Test
    void replyToReplyReturns400() throws Exception {
        String asker = registerAndToken("asker-c@test.edu");
        String answerer = registerAndToken("answerer-c@test.edu");
        long questionId = createQuestion(asker, "Depth question gamma");

        long topId = createAnswer(answerer, questionId, "Top answer", null);
        long replyId = createAnswer(asker, questionId, "First reply", topId);

        mockMvc.perform(post("/api/questions/" + questionId + "/answers")
                        .header("Authorization", "Bearer " + answerer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "bodyMd", "Reply to a reply",
                                "parentAnswerId", replyId))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void parentFromAnotherQuestionReturns400() throws Exception {
        String asker = registerAndToken("asker-d@test.edu");
        String answerer = registerAndToken("answerer-d@test.edu");
        long firstQuestionId = createQuestion(asker, "First question delta");
        long secondQuestionId = createQuestion(asker, "Second question delta");
        long foreignAnswerId = createAnswer(answerer, firstQuestionId, "Answer on first", null);

        mockMvc.perform(post("/api/questions/" + secondQuestionId + "/answers")
                        .header("Authorization", "Bearer " + answerer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "bodyMd", "Wrong question reply",
                                "parentAnswerId", foreignAnswerId))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unknownParentReturns404() throws Exception {
        String asker = registerAndToken("asker-e@test.edu");
        String answerer = registerAndToken("answerer-e@test.edu");
        long questionId = createQuestion(asker, "Parent missing question");

        mockMvc.perform(post("/api/questions/" + questionId + "/answers")
                        .header("Authorization", "Bearer " + answerer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "bodyMd", "Orphan reply",
                                "parentAnswerId", 999999))))
                .andExpect(status().isNotFound());
    }

    @Test
    void blankBodyReturns400() throws Exception {
        String asker = registerAndToken("asker-f@test.edu");
        String answerer = registerAndToken("answerer-f@test.edu");
        long questionId = createQuestion(asker, "Blank answer question");

        mockMvc.perform(post("/api/questions/" + questionId + "/answers")
                        .header("Authorization", "Bearer " + answerer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("bodyMd", "   "))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.bodyMd").exists());
    }

    @Test
    void anonymousCreateReturns401() throws Exception {
        String asker = registerAndToken("asker-g@test.edu");
        long questionId = createQuestion(asker, "Anonymous answer question");

        mockMvc.perform(post("/api/questions/" + questionId + "/answers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("bodyMd", "Anonymous answer"))))
                .andExpect(status().isUnauthorized());
    }

    private long createQuestion(String token, String title) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/questions")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "title", title,
                                "bodyMd", "question body",
                                "tags", List.of("dsa")))))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }

    private long createAnswer(String token, long questionId, String body, Long parentId) throws Exception {
        Map<String, Object> payload = parentId == null
                ? Map.of("bodyMd", body)
                : Map.of("bodyMd", body, "parentAnswerId", parentId);
        MvcResult result = mockMvc.perform(post("/api/questions/" + questionId + "/answers")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(payload)))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode node = objectMapper.readTree(result.getResponse().getContentAsString());
        return node.get("id").asLong();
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
