package com.example.gamequest;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.*;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ApiControllerTests {
    private static final String QUESTS = "/api/quests";
    private static final String ATTEMPTS = "/api/attempts";
    private static final String Q1_ATTEMPTS = QUESTS + "/1/attempts";
    private static final String QUEST = """
            {"title":"Training Run","difficulty":"EASY","passingScore":60,"rewardPoints":10}
            """;

    @Autowired WebApplicationContext context;
    @Autowired ObjectMapper json;
    private MockMvc mvc;

    @BeforeEach
    void configureMvc() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    @Test
    void swaggerDescribesExactlyTheThirteenOperations() throws Exception {
        String document = mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        var codes = new java.util.ArrayList<String>();
        for (var path : json.readTree(document).get("paths")) {
            for (var operation : path) {
                codes.add(operation.get("summary").asString().split(" ")[0]);
            }
        }
        assertThat(codes).containsExactlyInAnyOrder("A1", "A2", "P1", "P2", "P3", "P4", "P5",
                "C1", "C2", "C3", "C4", "C5", "C6");
    }

    @Test
    void attemptRejectsInjectedOwnerAndKeepsTheAuthenticatedIdentity() throws Exception {
        String token = login("omar");
        expectError(post(Q1_ATTEMPTS).header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"ownerId\":2,\"score\":40,\"completed\":false}"), 400, Q1_ATTEMPTS, "invalid request body");
        mvc.perform(get(ATTEMPTS + "/mine").header("Authorization", token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].ownerUsername").value("omar"));
    }

    @Test
    void signupCreatesAUserWhoCanLogInAndCannotSignUpTwice() throws Exception {
        String body = credentials("stage4-player", "test-password");
        mvc.perform(post("/api/auth/signup").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.role").value("USER"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
        assertThat(login("stage4-player", "test-password")).startsWith("Bearer ");
        expectError(post("/api/auth/signup").contentType(MediaType.APPLICATION_JSON).content(body),
                409, "/api/auth/signup", "username already exists");
    }

    @Test
    void wrongPasswordIsUnauthorized() throws Exception {
        expectError(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(credentials("mina", "incorrect")), 401, "/api/auth/login", "invalid username or password");
    }

    @Test
    void publicQuestAndAttemptListsIncludeOnlyMatchingRecords() throws Exception {
        mvc.perform(get(QUESTS)).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(3));
        mvc.perform(get(QUESTS).param("difficulty", "MEDIUM"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].title").value("Logic Gate"));
        mvc.perform(get(QUESTS + "/1")).andExpect(status().isOk()).andExpect(jsonPath("$.passingScore").value(60));
        mvc.perform(get(Q1_ATTEMPTS)).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].questId").value(1))
                .andExpect(jsonPath("$[0].ownerUsername").value("mina"));
    }

    @Test
    void adminCanCreateUpdateAndDeleteAnEmptyQuest() throws Exception {
        String token = login("admin");
        var created = mvc.perform(post(QUESTS).header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content(QUEST))
                .andExpect(status().isCreated()).andReturn().getResponse();
        String location = created.getHeader("Location");
        assertThat(location).isEqualTo(QUESTS + "/" + json.readTree(created.getContentAsString()).get("id").asLong());
        mvc.perform(put(location).header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content(QUEST.replace("Training Run", "Second Run")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.title").value("Second Run"));
        mvc.perform(delete(location).header("Authorization", token))
                .andExpect(status().isNoContent()).andExpect(content().string(""));
        expectError(get(location), 404, location, "quest not found");
    }

    @Test
    void ownerCanCreateReadEditAndDeleteAnAttempt() throws Exception {
        String token = login("omar");
        var created = mvc.perform(post(Q1_ATTEMPTS).header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content(attempt(60, true)))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.ownerUsername").value("omar"))
                .andExpect(jsonPath("$.questId").value(1)).andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andReturn().getResponse();
        String location = created.getHeader("Location");
        assertThat(location).isEqualTo(ATTEMPTS + "/" + json.readTree(created.getContentAsString()).get("id").asLong());
        mvc.perform(get(location).header("Authorization", token)).andExpect(status().isOk())
                .andExpect(jsonPath("$.score").value(60));
        mvc.perform(put(location).header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content(attempt(80, true))).andExpect(status().isOk()).andExpect(jsonPath("$.score").value(80));
        mvc.perform(delete(location).header("Authorization", token)).andExpect(status().isNoContent())
                .andExpect(content().string(""));
        expectError(get(location).header("Authorization", token), 404, location, "attempt not found");
    }

    @Test
    void mineListsOnlyTheAuthenticatedPlayersAttempts() throws Exception {
        mvc.perform(get(ATTEMPTS + "/mine").header("Authorization", login("mina"))).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(4))
                .andExpect(jsonPath("$[*].ownerUsername", org.hamcrest.Matchers.everyItem(
                        org.hamcrest.Matchers.is("mina"))));
    }

    @Test
    void duplicateCompletionReturns409WithProposalMessage() throws Exception {
        expectError(post(Q1_ATTEMPTS).header("Authorization", login("mina"))
                        .contentType(MediaType.APPLICATION_JSON).content(attempt(95, true)),
                409, Q1_ATTEMPTS, "a completed attempt already exists for quest 1");
    }

    @Test
    void lowCompletionReturns400WithProposalMessage() throws Exception {
        expectError(post(Q1_ATTEMPTS).header("Authorization", login("omar"))
                        .contentType(MediaType.APPLICATION_JSON).content(attempt(40, true)),
                400, Q1_ATTEMPTS, "completed requires score at least the quest passingScore");
    }

    @Test
    void anotherPlayerCannotEditReadOrDeleteAnAttempt() throws Exception {
        String token = login("omar");
        String path = ATTEMPTS + "/1";
        expectError(put(path).header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                .content(attempt(90, true)), 403, path, "only the owner can edit this attempt");
        expectError(get(path).header("Authorization", token), 403, path, "owner or admin access required");
        expectError(delete(path).header("Authorization", token), 403, path, "owner or admin access required");
    }

    @Test
    void adminCanReadAndDeleteAnotherPlayersAttempt() throws Exception {
        String token = login("admin");
        String path = ATTEMPTS + "/1";
        mvc.perform(get(path).header("Authorization", token)).andExpect(status().isOk())
                .andExpect(jsonPath("$.ownerUsername").value("mina"));
        expectError(put(path).header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content(attempt(91, true)), 403, path, "only the owner can edit this attempt");
        mvc.perform(delete(path).header("Authorization", token)).andExpect(status().isNoContent());
    }

    @Test
    void onlyAdminMayModifyQuests() throws Exception {
        String token = login("mina");
        expectError(post(QUESTS).header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                .content(QUEST), 403, QUESTS, "admin access required");
        expectError(put(QUESTS + "/1").header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                .content(QUEST), 403, QUESTS + "/1", "admin access required");
        expectError(delete(QUESTS + "/1").header("Authorization", token), 403, QUESTS + "/1", "admin access required");
    }

    @Test
    void missingOrInvalidTokenReturns401() throws Exception {
        String path = ATTEMPTS + "/mine";
        expectError(get(path), 401, path, "authentication required");
        expectError(get(path).header("Authorization", "Bearer broken"), 401, path, "authentication required");
    }

    @Test
    void deletingAQuestWithAttemptsReturns409() throws Exception {
        String path = QUESTS + "/1";
        expectError(delete(path).header("Authorization", login("admin")), 409, path, "quest has attempts");
    }

    @Test
    void invalidScoreAndMissingCompletedReturn400() throws Exception {
        String token = login("omar");
        expectError(post(Q1_ATTEMPTS).header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                .content(attempt(101, false)), 400, Q1_ATTEMPTS, "request has invalid fields")
                .andExpect(jsonPath("$.fieldErrors[0].field").value("score"));
        expectError(post(Q1_ATTEMPTS).header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"score\":50}"), 400, Q1_ATTEMPTS, "request has invalid fields")
                .andExpect(jsonPath("$.fieldErrors[0].field").value("completed"));
    }

    @Test
    void malformedJsonBadIdInvalidFilterAndUnknownRouteUseApiError() throws Exception {
        expectError(post("/api/auth/signup").contentType(MediaType.APPLICATION_JSON).content("{"),
                400, "/api/auth/signup", "invalid request body");
        expectError(get(QUESTS + "/abc"), 400, QUESTS + "/abc", "invalid parameter value");
        expectError(get(QUESTS).param("difficulty", "VERY_HARD"), 400, QUESTS, "invalid parameter value");
        expectError(get("/api/missing"), 404, "/api/missing", null);
    }

    private String login(String username) throws Exception {
        return login(username, username + "1234");
    }

    private String login(String username, String password) throws Exception {
        String response = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(credentials(username, password)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.account.username").value(username))
                .andExpect(jsonPath("$.account.passwordHash").doesNotExist())
                .andReturn().getResponse().getContentAsString();
        return "Bearer " + json.readTree(response).get("token").asString();
    }

    private String credentials(String username, String password) {
        return "{\"username\":\"%s\",\"password\":\"%s\"}".formatted(username, password);
    }

    private String attempt(int score, boolean completed) {
        return "{\"score\":%d,\"completed\":%s}".formatted(score, completed);
    }

    private ResultActions expectError(RequestBuilder request, int statusCode, String path, String expectedMessage)
            throws Exception {
        var result = mvc.perform(request).andExpect(status().is(statusCode))
                .andExpect(jsonPath("$.status").value(statusCode)).andExpect(jsonPath("$.error").isNotEmpty())
                .andExpect(jsonPath("$.path").value(path)).andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.fieldErrors").isArray());
        if (expectedMessage != null) {
            result.andExpect(jsonPath("$.message").value(expectedMessage));
        }
        return result;
    }
}
