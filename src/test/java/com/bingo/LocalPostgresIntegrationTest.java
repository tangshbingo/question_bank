package com.bingo;

import com.bingo.answer.dto.PracticeDtos;
import com.bingo.answer.service.PracticeService;
import com.bingo.collect.service.CollectionService;
import com.bingo.common.enums.ContentStatus;
import com.bingo.common.enums.ExamKind;
import com.bingo.common.enums.PracticeMode;
import com.bingo.common.enums.QuestionType;
import com.bingo.common.enums.Role;
import com.bingo.common.enums.UserStatus;
import com.bingo.common.error.BusinessException;
import com.bingo.common.error.ErrorCode;
import com.bingo.common.security.AuthUser;
import com.bingo.exam.dto.ExamDtos;
import com.bingo.exam.service.ExamService;
import com.bingo.question.dto.ContentDtos;
import com.bingo.question.service.ContentService;
import com.bingo.question.service.QuestionGradingService;
import com.bingo.user.entity.SysUser;
import com.bingo.user.dto.AuthDtos;
import com.bingo.user.mapper.SysUserMapper;
import com.bingo.user.service.AuthService;
import com.bingo.user.service.UserService;
import com.bingo.user.service.WechatJscode2SessionClient;
import com.bingo.wrong.service.WrongService;
import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * LocalPostgresIntegrationTest 测试类。
 *
 * @author tangsh
 * @since 2026-12-24
 */
@AutoConfigureMockMvc
@SpringBootTest(properties = {"app.bootstrap.enabled=false", "app.upload.avatar-directory=target/test-avatars"})
@Sql(scripts = {"/db/sql/01_schema.sql", "/db/sql/02_comments.sql", "/db/sql/demo/03_demo_data.sql"},
        executionPhase = Sql.ExecutionPhase.BEFORE_TEST_CLASS)
class LocalPostgresIntegrationTest {
    private static final EmbeddedPostgres POSTGRES = startPostgres();
    private static final AtomicInteger USER_SEQUENCE = new AtomicInteger();
    private SysUser authenticatedUser;

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> "jdbc:postgresql://localhost:" + POSTGRES.getPort()
                + "/postgres?stringtype=unspecified");
        registry.add("spring.datasource.username", () -> "postgres");
        registry.add("spring.datasource.password", () -> "");
    }

    @MockBean
    private StringRedisTemplate redis;
    @MockBean
    private WechatJscode2SessionClient wechatAuthGateway;
    private ValueOperations<String, String> valueOperations;
    @Autowired private SysUserMapper userMapper;
    @Autowired private PracticeService practiceService;
    @Autowired private ExamService examService;
    @Autowired private QuestionGradingService gradingService;
    @Autowired private WrongService wrongService;
    @Autowired private CollectionService collectionService;
    @Autowired private UserService userService;
    @Autowired private AuthService authService;
    @Autowired private ContentService contentService;
    @Autowired private MockMvc mockMvc;

    @AfterAll
    static void closePostgres() throws IOException {
        POSTGRES.close();
    }

    @BeforeEach
    void authenticate() {
        valueOperations = mock(ValueOperations.class);
        when(redis.opsForValue()).thenReturn(valueOperations);
        SysUser user = new SysUser();
        user.setUsername("local_it_user_" + USER_SEQUENCE.incrementAndGet());
        user.setPasswordHash("not-used");
        user.setNickname("Local IT");
        user.setRole(Role.ADMIN);
        user.setStatus(UserStatus.ACTIVE);
        userMapper.insert(user);
        var auth = new UsernamePasswordAuthenticationToken(new AuthUser(user.getId(), user.getUsername(), "ADMIN"), null,
                List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));
        authenticatedUser = user;
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    @Test
    void coreFlowsRunAgainstRealPostgres() {
        PracticeDtos.SessionView session = practiceService.start(
                new PracticeDtos.StartRequest(PracticeMode.RANDOM, 1001L, null, 2));
        assertThat(session.total()).isEqualTo(2);
        Long questionId = session.currentQuestion().id();
        var feedback = practiceService.submit(session.id(), new PracticeDtos.SubmitRequest(questionId,
                gradingService.correctKeys(questionId)));
        assertThat(feedback.correct()).isTrue();

        ExamDtos.ExamSessionView exam = examService.start(3001L);
        assertThat(exam.questions()).hasSize(4);
        boolean first = true;
        for (ExamDtos.ExamQuestionView question : exam.questions()) {
            List<String> correct = gradingService.correctKeys(question.questionId());
            List<String> selected = first ? wrongSelection(question, correct) : correct;
            first = false;
            examService.saveAnswer(exam.recordId(), new ExamDtos.SaveAnswerRequest(question.questionId(), selected));
        }
        ExamDtos.ExamReport report = examService.submit(exam.recordId());
        assertThat(report.earnedScore()).isEqualByComparingTo(new BigDecimal("75"));
        assertThat(report.passed()).isTrue();
        assertThat(report.correctCount()).isEqualTo(3);

        assertThat(wrongService.list(false, 1, 20).total()).isEqualTo(1);
        assertThat(wrongService.list(false, 1, 20).records().get(0).id()).isNotNull();
        assertThat(contentService.publicQuestion(2001L).collected()).isFalse();
        collectionService.collect(2001L);
        // 再次收藏会触发唯一键冲突，但 ON CONFLICT DO NOTHING 不应让事务进入 aborted 状态。
        collectionService.collect(2001L);
        assertThat(collectionService.list(1, 20).total()).isEqualTo(1);
        assertThat(contentService.publicQuestion(2001L).collected()).isTrue();
        assertThat(userService.home().study().today().answered()).isGreaterThanOrEqualTo(5);

        ExamDtos.ExamSessionView randomExam = examService.start(3002L);
        assertThat(randomExam.questions()).hasSize(3);
    }

    @Test
    void openApiIncludesControllerTagsAndOperationSummaries() throws Exception {
        String body = mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertThat(body).contains("认证接口", "用户注册并返回访问令牌与刷新令牌", "后台内容管理", "发布或归档题目");
    }
    @Test
    void adminCanAuthorAndPublishContentAndPapers() {
        ContentDtos.BankView bank = contentService.createBank(new ContentDtos.BankRequest("Integration Bank", "test", null, 1));
        contentService.updateBankStatus(bank.id(), ContentStatus.PUBLISHED);
        ContentDtos.CategoryView category = contentService.createCategory(
                new ContentDtos.CategoryRequest(bank.id(), null, "Chapter 1", "chapter-1", 1));
        ContentDtos.QuestionAdminView question = contentService.createQuestion(new ContentDtos.QuestionRequest(
                bank.id(), category.id(), QuestionType.SINGLE, "2 + 2 = ?", "基础算术", 1,
                List.of(new ContentDtos.OptionInput("A", "3", false), new ContentDtos.OptionInput("B", "4", true))));
        contentService.updateQuestionStatus(question.id(), ContentStatus.PUBLISHED);
        assertThat(contentService.publicQuestion(question.id()).options()).hasSize(2);
        assertThatThrownBy(() -> contentService.updateQuestion(question.id(), new ContentDtos.QuestionRequest(
                bank.id(), category.id(), QuestionType.SINGLE, "changed", null, 1,
                List.of(new ContentDtos.OptionInput("A", "3", false), new ContentDtos.OptionInput("B", "4", true)))))
                .hasMessageContaining("不可修改");

        ExamDtos.PaperAdminView fixed = examService.createPaper(new ExamDtos.PaperRequest(
                "Integration Fixed", "fixed paper", ExamKind.FIXED, bank.id(), 10, new BigDecimal("6"), null,
                List.of(new ExamDtos.PaperQuestionInput(question.id(), new BigDecimal("10"), 1))));
        examService.updatePaperStatus(fixed.paper().id(), ContentStatus.PUBLISHED);
        assertThat(examService.publicPaper(fixed.paper().id()).totalScore()).isEqualByComparingTo("10");

        ExamDtos.PaperAdminView random = examService.createPaper(new ExamDtos.PaperRequest(
                "Integration Random", "random paper", ExamKind.RANDOM, bank.id(), 10, new BigDecimal("6"),
                new ExamDtos.RandomRuleInput(java.util.Map.of(QuestionType.SINGLE, 1), null, new BigDecimal("10")), null));
        examService.updatePaperStatus(random.paper().id(), ContentStatus.PUBLISHED);
        assertThat(random.paper().questionCount()).isEqualTo(1);
    }

    private List<String> wrongSelection(ExamDtos.ExamQuestionView question, List<String> correct) {
        return question.options().stream().map(o -> o.optionKey()).filter(k -> !correct.contains(k))
                .findFirst().map(List::of).orElse(List.of(question.options().get(0).optionKey()));
    }

    private static EmbeddedPostgres startPostgres() {
        try {
            return EmbeddedPostgres.builder().start();
        } catch (IOException ex) {
            throw new ExceptionInInitializerError(ex);
        }
    }
    @Test
    void wechatLoginCreatesAccountAndReusesSameOpenId() {
        String openid = "openid_reuse_" + UUID.randomUUID();
        when(wechatAuthGateway.exchangeOpenId(anyString())).thenReturn(openid);

        AuthDtos.TokenResponse first = authService.wechatLogin(new AuthDtos.WechatLoginRequest("first-code"));
        AuthDtos.TokenResponse second = authService.wechatLogin(new AuthDtos.WechatLoginRequest("second-code"));

        assertThat(second.user().id()).isEqualTo(first.user().id());
        assertThat(first.newUser()).isTrue();
        assertThat(second.newUser()).isFalse();
        assertThat(first.user().nickname()).isEqualTo("微信用户");
        assertThat(first.user().avatarUrl()).isNull();
        SysUser saved = userMapper.selectOne(com.baomidou.mybatisplus.core.toolkit.Wrappers.<SysUser>lambdaQuery()
                .eq(SysUser::getWechatOpenid, openid));
        assertThat(saved).isNotNull();
        assertThat(saved.getPasswordHash()).isNull();
        assertThat(saved.getUsername()).doesNotContain(openid);
    }

    @Test
    void disabledWechatAccountCannotLoginOrRegisterAgain() {
        String openid = "openid_disabled_" + UUID.randomUUID();
        SysUser disabled = new SysUser();
        disabled.setUsername("wx_disabled_" + USER_SEQUENCE.incrementAndGet());
        disabled.setWechatOpenid(openid);
        disabled.setNickname("已停用用户");
        disabled.setRole(Role.USER);
        disabled.setStatus(UserStatus.DISABLED);
        userMapper.insert(disabled);
        when(wechatAuthGateway.exchangeOpenId(anyString())).thenReturn(openid);

        assertThatThrownBy(() -> authService.wechatLogin(new AuthDtos.WechatLoginRequest("disabled-code")))
                .isInstanceOfSatisfying(BusinessException.class, ex -> {
                    assertThat(ex.getCode()).isEqualTo(ErrorCode.FORBIDDEN);
                    assertThat(ex.getStatus().value()).isEqualTo(403);
                });
    }

    @Test
    void concurrentFirstWechatLoginCreatesOnlyOneAccount() throws Exception {
        String openid = "openid_concurrent_" + UUID.randomUUID();
        CyclicBarrier barrier = new CyclicBarrier(2);
        when(wechatAuthGateway.exchangeOpenId(anyString())).thenAnswer(invocation -> {
            barrier.await(5, TimeUnit.SECONDS);
            return openid;
        });
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<AuthDtos.TokenResponse> first = executor.submit(
                    () -> authService.wechatLogin(new AuthDtos.WechatLoginRequest("code-a")));
            Future<AuthDtos.TokenResponse> second = executor.submit(
                    () -> authService.wechatLogin(new AuthDtos.WechatLoginRequest("code-b")));
            assertThat(first.get(10, TimeUnit.SECONDS).user().id())
                    .isEqualTo(second.get(10, TimeUnit.SECONDS).user().id());
        } finally {
            executor.shutdownNow();
        }
        long count = userMapper.selectCount(com.baomidou.mybatisplus.core.toolkit.Wrappers.<SysUser>lambdaQuery()
                .eq(SysUser::getWechatOpenid, openid));
        assertThat(count).isEqualTo(1);
    }
    @Test
    void savesOptionalWechatNicknameAndUploadedAvatar() {
        AuthDtos.UserView updated = userService.updateProfile(
                new AuthDtos.UpdateProfileRequest("微信昵称", null, null, null));
        assertThat(updated.nickname()).isEqualTo("微信昵称");

        byte[] png = new byte[]{(byte) 0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a};
        MockMultipartFile file = new MockMultipartFile("file", "avatar.png", "image/png", png);
        AuthDtos.UserView withAvatar = userService.updateAvatar(file);
        assertThat(withAvatar.avatarUrl()).startsWith("/uploads/avatars/");
        String filename = withAvatar.avatarUrl().substring(withAvatar.avatarUrl().lastIndexOf('/') + 1);
        assertThat(Path.of("target/test-avatars", filename)).exists();
    }
}




