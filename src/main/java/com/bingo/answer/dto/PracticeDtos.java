package com.bingo.answer.dto;

import com.bingo.common.enums.PracticeMode;
import com.bingo.common.enums.PracticeStatus;
import com.bingo.common.enums.QuestionType;
import com.bingo.question.dto.ContentDtos;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * 练习开始、会话进度、提交反馈和答题历史的数据传输对象。
 *
 * @author tangsh
 * @since 2026-12-24
 */
public final class PracticeDtos {
    private PracticeDtos() {
    }

    public record StartRequest(@NotNull PracticeMode mode, Long bankId, Long categoryId,
                               @Min(1) @Max(100) Integer count) {
    }

    public record SessionView(Long id, PracticeMode mode, PracticeStatus status, Long bankId, Long categoryId,
                              int total, int currentIndex, int answeredCount, int correctCount,
                              OffsetDateTime startedAt, OffsetDateTime lastActiveAt,
                              ContentDtos.QuestionPublicView currentQuestion) {
    }

    public record SubmitRequest(@NotNull Long questionId, @NotNull @Valid List<String> selectedKeys) {
    }

    public record Feedback(Long questionId, boolean correct, List<String> correctKeys, String analysis,
                           boolean sessionComplete, ContentDtos.QuestionPublicView nextQuestion) {
    }

    public record AnswerHistoryItem(Long id, Long questionId, String stem, QuestionType type,
                                    List<String> selectedKeys, List<String> correctKeys,
                                    boolean correct, OffsetDateTime answeredAt) {
    }
}




