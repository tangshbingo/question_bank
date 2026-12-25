package com.bingo.collect.service;

import com.bingo.collect.dto.CollectDtos;
import com.bingo.common.api.PageResponse;

import java.util.List;

/**
 * 收藏业务接口。
 *
 * @author tangsh
 * @since 2026-12-24
 */
public interface CollectionService {
    void collect(Long questionId);

    void remove(Long questionId);

    PageResponse<CollectDtos.CollectView> list(long page, long size);

    long count(Long userId);

    List<Long> collectedQuestionIds(Long userId);
}

