package com.bingo.wrong.service;

import com.bingo.common.api.PageResponse;
import com.bingo.wrong.dto.WrongDtos;

import java.util.List;

/**
 * 错题业务接口。
 *
 * @author tangsh
 * @since 2026-12-24
 */
public interface WrongService {
    void recordOutcome(Long userId, Long questionId, boolean correct);

    PageResponse<WrongDtos.WrongView> list(Boolean mastered, long page, long size);

    long unmasteredCount(Long userId);

    List<Long> activeQuestionIds(Long userId);

    WrongDtos.WrongView setMastered(Long id, boolean mastered);

    void delete(Long id);
}

