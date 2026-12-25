package com.bingo;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.bingo.common.enums.Role;
import com.bingo.common.enums.UserStatus;
import com.bingo.user.entity.SysUser;
import com.bingo.user.mapper.SysUserMapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * QuestionBankIT 测试类。
 *
 * @author tangsh
 * @since 2026-12-24
 */
@EnabledIfEnvironmentVariable(named = "RUN_INTEGRATION_TESTS", matches = "true")
@AutoConfigureMockMvc
@SpringBootTest(properties = "app.bootstrap.enabled=false")
@Sql(scripts = {"/db/sql/01_schema.sql", "/db/sql/02_comments.sql", "/db/sql/demo/03_demo_data.sql"},
        executionPhase = Sql.ExecutionPhase.BEFORE_TEST_CLASS)
class QuestionBankIT {
    private static final boolean ENABLED = "true".equalsIgnoreCase(System.getenv("RUN_INTEGRATION_TESTS"));
    private static final String TEST_DB_PASSWORD = UUID.randomUUID().toString().replace("-", "");
    private static final String TEST_REDIS_PASSWORD = UUID.randomUUID().toString().replace("-", "");
    private static final String TEST_ADMIN_PASSWORD = UUID.randomUUID().toString();
    private static final String TEST_USER_PASSWORD = UUID.randomUUID().toString();
    private static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("question_bank_it").withUsername("it").withPassword(TEST_DB_PASSWORD);
    private static final GenericContainer<?> REDIS = new GenericContainer<>(DockerImageName.parse("redis:7-alpine"))
            .withExposedPorts(6379).withCommand("redis-server", "--requirepass", TEST_REDIS_PASSWORD);

    static {
        if (ENABLED) {
            POSTGRES.start();
            REDIS.start();
        }
    }

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        if (!ENABLED) return;
        registry.add("spring.datasource.url", () -> POSTGRES.getJdbcUrl() + "?stringtype=unspecified");
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.data.redis.host", REDIS::getHost);
        registry.add("spring.data.redis.port", () -> REDIS.getMappedPort(6379));
        registry.add("spring.data.redis.database", () -> "16");
        registry.add("spring.data.redis.password", () -> TEST_REDIS_PASSWORD);
    }

    @AfterAll
    static void stopContainers() {
        if (ENABLED) {
            REDIS.stop();
            POSTGRES.stop();
        }
    }

    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private SysUserMapper userMapper;
    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void createAdmin() {
        if (userMapper.selectCount(Wrappers.<SysUser>lambdaQuery().eq(SysUser::getUsername, "it_admin")) > 0) return;
        SysUser admin = new SysUser();
        admin.setUsername("it_admin");
        admin.setPasswordHash(passwordEncoder.encode(TEST_ADMIN_PASSWORD));
        admin.setNickname("Integration Admin");
        admin.setRole(Role.ADMIN);
        admin.setStatus(UserStatus.ACTIVE);
        userMapper.insert(admin);
    }

    @Test
    void completesPracticeAndExamFlow() throws Exception {
        String adminToken = login("it_admin", TEST_ADMIN_PASSWORD);
        JsonNode registered = call(post("/api/v1/auth/register"), null,
                Map.of("username", "it_user", "password", TEST_USER_PASSWORD, "nickname", "IT User"), 200);
        String userToken = registered.at("/data/accessToken").asText();

        JsonNode practice = call(post("/api/v1/practice/sessions"), userToken,
                Map.of("mode", "RANDOM", "bankId", 1001, "count", 2), 200);
        long sessionId = practice.at("/data/id").asLong();
        JsonNode question = practice.at("/data/currentQuestion");
        long questionId = question.get("id").asLong();
        String correctKey = correctKeys(adminToken, questionId).get(0);
        JsonNode feedback = call(post("/api/v1/practice/sessions/{id}/answers", sessionId), userToken,
                Map.of("questionId", questionId, "selectedKeys", List.of(correctKey)), 200);
        assertThat(feedback.at("/data/correct").asBoolean()).isTrue();

        call(put("/api/v1/collections/{id}", questionId), userToken, null, 200);
        JsonNode collections = call(get("/api/v1/collections"), userToken, null, 200);
        assertThat(collections.at("/data/total").asLong()).isEqualTo(1);

        JsonNode exam = call(post("/api/v1/exam-papers/3001/start"), userToken, null, 200);
        long recordId = exam.at("/data/recordId").asLong();
        JsonNode examQuestions = exam.at("/data/questions");
        assertThat(examQuestions).hasSize(4);
        boolean first = true;
        for (JsonNode item : examQuestions) {
            long qid = item.get("questionId").asLong();
            List<String> correct = correctKeys(adminToken, qid);
            List<String> selected;
            if (first) {
                selected = item.get("options").findValuesAsText("optionKey").stream()
                        .filter(k -> !correct.contains(k)).findFirst().map(List::of).orElse(List.of("A"));
                first = false;
            } else {
                selected = correct;
            }
            call(put("/api/v1/exam-records/{id}/answers", recordId), userToken,
                    Map.of("questionId", qid, "selectedKeys", selected), 200);
        }
        JsonNode report = call(post("/api/v1/exam-records/{id}/submit", recordId), userToken, null, 200);
        assertThat(report.at("/data/earnedScore").decimalValue()).isEqualByComparingTo("75");
        assertThat(report.at("/data/passed").asBoolean()).isTrue();
        assertThat(report.at("/data/correctCount").asInt()).isEqualTo(3);

        JsonNode wrong = call(get("/api/v1/wrong-questions"), userToken, null, 200);
        assertThat(wrong.at("/data/total").asLong()).isEqualTo(1);
        JsonNode home = call(get("/api/v1/home"), userToken, null, 200);
        assertThat(home.at("/data/study/today/answered").asInt()).isGreaterThanOrEqualTo(6);

        JsonNode randomExam = call(post("/api/v1/exam-papers/3002/start"), userToken, null, 200);
        assertThat(randomExam.at("/data/questions")).hasSize(3);
    }

    private String login(String username, String password) throws Exception {
        return call(post("/api/v1/auth/login"), null, Map.of("username", username, "password", password), 200)
                .at("/data/accessToken").asText();
    }

    private List<String> correctKeys(String adminToken, long questionId) throws Exception {
        JsonNode question = call(get("/api/v1/admin/questions/{id}", questionId), adminToken, null, 200);
        List<String> keys = new ArrayList<>();
        for (JsonNode option : question.at("/data/options")) {
            if (option.get("correct").asBoolean()) keys.add(option.get("optionKey").asText());
        }
        return keys;
    }

    private JsonNode call(MockHttpServletRequestBuilder builder, String token, Object body, int expectedStatus) throws Exception {
        if (token != null) builder.header("Authorization", "Bearer " + token);
        if (body != null) builder.contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(body));
        MvcResult result = mvc.perform(builder).andExpect(status().is(expectedStatus)).andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }
}





