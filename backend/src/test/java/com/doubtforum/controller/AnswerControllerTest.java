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
                .andExpect(jsonPath("$.userVote").value(nullValue()))
                .andExpect(jsonPath("$.verified").value(false))
                .andExpect(jsonPath("$.author.role").value("STUDENT"))
                .andExpect(jsonPath("$.upvoteCount").value(0))
                .andExpect(jsonPath("$.isAccepted").value(false))
                .andExpect(jsonPath("$.comments").isEmpty());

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
