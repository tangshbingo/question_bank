package com.bingo.wrong.dto;

import com.bingo.question.dto.ContentDtos;
import jakarta.validation.constraints.NotNull;

import java.time.OffsetDateTime;

/**
 * 错题列表和掌握状态更新的数据传输对象。
 *
 * @author tangsh
 * @since 2026-12-24
 */
public final class WrongDtos {
    private WrongDtos() {
    }

    public record WrongView(Long id, ContentDtos.QuestionPublicView question, int wrongCount, int consecutiveCorrect,
                            boolean mastered, OffsetDateTime lastWrongAt, OffsetDateTime lastAnsweredAt) {
    }

    public record MasteryRequest(@NotNull Boolean mastered) {
    }
}





