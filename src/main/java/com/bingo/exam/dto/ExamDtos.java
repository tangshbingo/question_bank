package com.bingo.exam.dto;

import com.bingo.common.enums.ContentStatus;
import com.bingo.common.enums.ExamKind;
import com.bingo.common.enums.ExamStatus;
import com.bingo.common.enums.QuestionType;
import com.bingo.question.dto.ContentDtos;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

/**
 * 试卷配置、开考会话、答案保存和成绩报告的数据传输对象。
 *
 * @author tangsh
 * @since 2026-12-24
 */
public final class ExamDtos {
    private ExamDtos() {
    }

    public record RandomRuleInput(@NotEmpty Map<QuestionType, Integer> typeCounts,
                                  @Min(1) Integer difficulty,
                                  @NotNull @DecimalMin("0.01") BigDecimal scorePerQuestion) {
    }

    public record PaperQuestionInput(@NotNull Long questionId, @NotNull @DecimalMin("0.01") BigDecimal score,
                                     Integer sortOrder) {
    }

    public record PaperRequest(@NotBlank @Size(max = 160) String title, String description,
                               @NotNull ExamKind kind, Long bankId, @NotNull @Min(1) Integer durationMinutes,
                               @NotNull @DecimalMin("0") BigDecimal passScore,
                               @Valid RandomRuleInput randomRule,
                               @Valid List<PaperQuestionInput> questions) {
    }

    public record PaperSummary(Long id, String title, String description, ExamKind kind, Long bankId,
                               int durationMinutes, BigDecimal totalScore, BigDecimal passScore,
                               int questionCount, ContentStatus status, OffsetDateTime updatedAt) {
    }

    public record PaperQuestionAdminView(Long questionId, BigDecimal score, int sortOrder,
                                         ContentDtos.QuestionAdminView question) {
    }

    public record PaperAdminView(PaperSummary paper, RandomRuleInput randomRule,
                                 List<PaperQuestionAdminView> questions) {
    }

    public record ExamQuestionView(Long questionId, int position, QuestionType type, String stem,
                                   int difficulty, List<ContentDtos.PublicOption> options,
                                   BigDecimal fullScore, List<String> selectedKeys, boolean collected) {
    }

    public record ExamSessionView(Long recordId, Long paperId, String title, ExamStatus status,
                                  OffsetDateTime startedAt, OffsetDateTime deadlineAt, long remainingSeconds,
                                  BigDecimal totalScore, BigDecimal earnedScore, List<ExamQuestionView> questions) {
    }

    public record SaveAnswerRequest(@NotNull Long questionId, @NotNull @Valid List<String> selectedKeys) {
    }

    public record ExamAnswerReview(Long questionId, int position, QuestionType type, String stem,
                                   List<ContentDtos.PublicOption> options, List<String> selectedKeys,
                                   List<String> correctKeys, boolean correct, BigDecimal earnedScore,
                                   BigDecimal fullScore, String analysis, boolean collected) {
    }

    public record ExamReport(Long recordId, Long paperId, String title, ExamKind kind, ExamStatus status,
                             OffsetDateTime startedAt, OffsetDateTime submittedAt, Integer durationSeconds,
                             BigDecimal totalScore, BigDecimal earnedScore, BigDecimal passScore, boolean passed,
                             int correctCount, int questionCount, double accuracy,
                             List<ExamAnswerReview> answers) {
    }

    public record ExamRecordSummary(Long id, Long paperId, String title, ExamKind kind, ExamStatus status,
                                    OffsetDateTime startedAt, OffsetDateTime submittedAt,
                                    BigDecimal totalScore, BigDecimal earnedScore, BigDecimal passScore,
                                    Boolean passed, Integer durationSeconds) {
    }
}






