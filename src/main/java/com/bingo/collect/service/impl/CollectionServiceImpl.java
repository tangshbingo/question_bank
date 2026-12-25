package com.bingo.collect.service.impl;

import com.bingo.collect.service.CollectionService;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.bingo.collect.dto.CollectDtos;
import com.bingo.collect.entity.UserCollect;
import com.bingo.collect.mapper.UserCollectMapper;
import com.bingo.collect.store.UserCollectionStore;
import com.bingo.common.api.PageResponse;
import com.bingo.common.enums.ContentStatus;
import com.bingo.common.security.SecurityUtils;
import com.bingo.question.entity.Question;
import com.bingo.question.mapper.QuestionMapper;
import com.bingo.question.service.ContentService;
import com.bingo.question.service.QuestionGradingService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 收藏与取消收藏。收藏操作通过 PostgreSQL ON CONFLICT DO NOTHING 保持并发幂等，不会破坏当前事务。
 *
 * @author tangsh
 * @since 2026-12-24
 */
@Service
public class CollectionServiceImpl implements CollectionService {
    private final UserCollectMapper collectMapper;
    private final QuestionMapper questionMapper;
    private final QuestionGradingService gradingService;
    private final ContentService contentService;
    private final UserCollectionStore collectionStore;

    public CollectionServiceImpl(UserCollectMapper collectMapper, QuestionMapper questionMapper,
                             QuestionGradingService gradingService, ContentService contentService,
                             UserCollectionStore collectionStore) {
        this.collectMapper = collectMapper;
        this.questionMapper = questionMapper;
        this.gradingService = gradingService;
        this.contentService = contentService;
        this.collectionStore = collectionStore;
    }

    @Transactional
    @Override
    public void collect(Long questionId) {
        gradingService.requirePublished(questionId);
        Long userId = SecurityUtils.currentUserId();
        // 直接依赖数据库唯一约束执行幂等插入，避免捕获唯一键异常后 PostgreSQL 事务进入 aborted 状态。
        collectMapper.insertIgnore(userId, questionId);
        collectionStore.addAfterCommit(userId, questionId);
    }

    @Transactional
    @Override
    public void remove(Long questionId) {
        Long userId = SecurityUtils.currentUserId();
        collectMapper.delete(Wrappers.<UserCollect>lambdaQuery()
                .eq(UserCollect::getUserId, userId)
                .eq(UserCollect::getQuestionId, questionId));
        collectionStore.removeAfterCommit(userId, questionId);
    }

    @Override

    public PageResponse<CollectDtos.CollectView> list(long page, long size) {
        Page<UserCollect> result = collectMapper.selectPage(new Page<>(Math.max(1, page), Math.min(100, Math.max(1, size))),
                Wrappers.<UserCollect>lambdaQuery().eq(UserCollect::getUserId, SecurityUtils.currentUserId())
                        .orderByDesc(UserCollect::getCreatedAt));
        return PageResponse.of(result.getRecords().stream().map(c -> new CollectDtos.CollectView(
                        contentService.publicQuestionView(contentService.requireQuestion(c.getQuestionId())), c.getCreatedAt())).toList(),
                result.getTotal(), result.getCurrent(), result.getSize());
    }

    @Override

    public long count(Long userId) {
        return collectMapper.selectCount(Wrappers.<UserCollect>lambdaQuery().eq(UserCollect::getUserId, userId));
    }

    @Override

    public List<Long> collectedQuestionIds(Long userId) {
        return collectionStore.getCollectedIds(userId).stream()
                .filter(id -> {
                    Question q = questionMapper.selectById(id);
                    return q != null && q.getStatus() == ContentStatus.PUBLISHED;
                }).toList();
    }
}













