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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:questiontest;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "app.jwt-secret=test-secret-key-for-doubt-forum-tests-32chars",
        "app.college-email-domain=test.edu"
})
@AutoConfigureMockMvc
class QuestionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void createQuestionWithNewTagCreatesTagRow() throws Exception {
        String token = registerAndToken("asker1@test.edu");

        mockMvc.perform(post("/api/questions")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "title", "How does inorder traversal work?",
                                "bodyMd", "Traversing a BST in Java",
                                "tags", List.of("os-lab")))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tags[*].slug").value(org.hamcrest.Matchers.hasItem("os-lab")));

        mockMvc.perform(get("/api/tags"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("[*].slug").value(org.hamcrest.Matchers.hasItem("os-lab")));
    }

    @Test
    void createQuestionWithSixTagsReturns400() throws Exception {
        String token = registerAndToken("asker2@test.edu");

        mockMvc.perform(post("/api/questions")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "title", "Too many tags",
                                "bodyMd", "body",
                                "tags", List.of("a", "b", "c", "d", "e", "f")))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.tags").exists());
    }

    @Test
    void createQuestionWithBlankTitleReturns400() throws Exception {
        String token = registerAndToken("asker3@test.edu");

        mockMvc.perform(post("/api/questions")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "title", "   ",
                                "bodyMd", "body",
                                "tags", List.of("dsa")))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.title").exists());
    }

    @Test
    void otherUserCannotEditOrDeleteQuestion() throws Exception {
        String owner = registerAndToken("owner@test.edu");
        String intruder = registerAndToken("intruder@test.edu");

        MvcResult created = mockMvc.perform(post("/api/questions")
                        .header("Authorization", "Bearer " + owner)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "title", "Owner question",
                                "bodyMd", "owner body",
                                "tags", List.of("dsa")))))
                .andExpect(status().isCreated())
                .andReturn();
        long id = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        String updateBody = json(Map.of(
                "title", "Hijacked",
                "bodyMd", "hijacked body",
                "tags", List.of("dbms")));
        mockMvc.perform(put("/api/questions/" + id)
                        .header("Authorization", "Bearer " + intruder)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/questions/" + id)
                        .header("Authorization", "Bearer " + intruder))
                .andExpect(status().isForbidden());

        // Owner edit + delete still work, and the tag survives deletion.
        mockMvc.perform(put("/api/questions/" + id)
                        .header("Authorization", "Bearer " + owner)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "title", "Owner question keepme",
                                "bodyMd", "edited body",
                                "tags", List.of("keepme-tag")))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Owner question keepme"));

        mockMvc.perform(delete("/api/questions/" + id)
                        .header("Authorization", "Bearer " + owner))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/tags"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("[*].slug").value(org.hamcrest.Matchers.hasItem("keepme-tag")));
    }

    @Test
    void missingQuestionReturns404() throws Exception {
        mockMvc.perform(get("/api/questions/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void tagFilterIsOrAndKeywordSearchFilters() throws Exception {
        String token = registerAndToken("filteruser@test.edu");
        createQuestion(token, "Filter Alpha DSA question", "body alpha", List.of("dsa"));
        createQuestion(token, "Filter Beta DBMS question", "body filterbstalpha inside", List.of("dbms"));
        createQuestion(token, "Filter Gamma OS question", "body gamma", List.of("os"));

        mockMvc.perform(get("/api/questions").param("tag", "dsa,dbms"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].title").value(
                        org.hamcrest.Matchers.hasItems(
                                "Filter Alpha DSA question", "Filter Beta DBMS question")))
                .andExpect(jsonPath("$.content[*].title").value(
                        org.hamcrest.Matchers.not(org.hamcrest.Matchers.hasItem("Filter Gamma OS question"))));

        mockMvc.perform(get("/api/questions").param("q", "filterbstalpha"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].title").value("Filter Beta DBMS question"));

        mockMvc.perform(get("/api/questions").param("tag", "no-such-tag-xyz"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.content").isEmpty());
    }

    @Test
    void oversizedBodiesReturn400WithFieldErrors() throws Exception {
        String token = registerAndToken("oversized@test.edu");
        String oversized = "x".repeat(10001);

        mockMvc.perform(post("/api/questions")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "title", "Oversized question body",
                                "bodyMd", oversized,
                                "tags", List.of("dsa")))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.bodyMd").exists());

        MvcResult created = mockMvc.perform(post("/api/questions")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "title", "Normal question for oversized answer",
                                "bodyMd", "normal body",
                                "tags", List.of("dsa")))))
                .andExpect(status().isCreated())
                .andReturn();
        long questionId = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/questions/" + questionId + "/answers")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("bodyMd", oversized))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.bodyMd").exists());
    }

    @Test
    void pageBeyondLastReturns200WithEmptyContent() throws Exception {
        mockMvc.perform(get("/api/questions").param("page", "999").param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty());
    }

    private void createQuestion(String token, String title, String body, List<String> tags) throws Exception {
        mockMvc.perform(post("/api/questions")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "title", title,
                                "bodyMd", body,
                                "tags", tags))))
                .andExpect(status().isCreated());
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
        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsString());
        return body.get("token").asText();
    }

    private String json(Object value) throws Exception {
        return objectMapper.writeValueAsString(value);
    }
}
