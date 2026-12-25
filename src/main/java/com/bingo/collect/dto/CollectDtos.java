package com.bingo.collect.dto;

import com.bingo.question.dto.ContentDtos;

import java.time.OffsetDateTime;

/**
 * 收藏列表响应对象。
 *
 * @author tangsh
 * @since 2026-12-24
 */
public final class CollectDtos {
    private CollectDtos() {
    }

    public record CollectView(ContentDtos.QuestionPublicView question, OffsetDateTime collectedAt) {
    }
}





