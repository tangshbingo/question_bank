package com.bingo.wrong.service.impl;

import com.bingo.wrong.service.WrongService;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.bingo.common.api.PageResponse;
import com.bingo.common.enums.ContentStatus;
import com.bingo.common.error.BusinessException;
import com.bingo.common.security.SecurityUtils;
import com.bingo.question.entity.Question;
import com.bingo.question.mapper.QuestionMapper;
import com.bingo.question.service.ContentService;
import com.bingo.wrong.dto.WrongDtos;
import com.bingo.wrong.entity.UserWrong;
import com.bingo.wrong.mapper.UserWrongMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * 错题查询、自动入库和掌握状态管理。答错通过 PostgreSQL upsert 原子累加次数并重置连续答对；答对只更新已存在的错题记录。
 *
 * @author tangsh
 * @since 2026-12-24
 */
@Service
public class WrongServiceImpl implements WrongService {
    private final UserWrongMapper wrongMapper;
    private final QuestionMapper questionMapper;
    private final ContentService contentService;

    public WrongServiceImpl(UserWrongMapper wrongMapper, QuestionMapper questionMapper, ContentService contentService) {
        this.wrongMapper = wrongMapper;
        this.questionMapper = questionMapper;
        this.contentService = contentService;
    }

    @Transactional
    /** 在练习或考试判分后调用；SQL 层原子更新，避免并发答题导致错题计数丢失。 */
    @Override
    public void recordOutcome(Long userId, Long questionId, boolean correct) {
        if (correct) wrongMapper.recordCorrect(userId, questionId);
        else wrongMapper.recordWrong(userId, questionId);
    }

    @Override

    public PageResponse<WrongDtos.WrongView> list(Boolean mastered, long page, long size) {
        Long userId = SecurityUtils.currentUserId();
        Page<UserWrong> result = wrongMapper.selectPage(new Page<>(Math.max(1, page), Math.min(100, Math.max(1, size))),
                Wrappers.<UserWrong>lambdaQuery().eq(UserWrong::getUserId, userId)
                        .eq(mastered != null, UserWrong::getMastered, mastered)
                        .orderByDesc(UserWrong::getLastWrongAt));
        List<WrongDtos.WrongView> records = result.getRecords().stream().map(this::view).toList();
        return PageResponse.of(records, result.getTotal(), result.getCurrent(), result.getSize());
    }

    @Override

    public long unmasteredCount(Long userId) {
        return wrongMapper.selectCount(Wrappers.<UserWrong>lambdaQuery()
                .eq(UserWrong::getUserId, userId).eq(UserWrong::getMastered, false));
    }

    @Override

    public List<Long> activeQuestionIds(Long userId) {
        return wrongMapper.selectList(Wrappers.<UserWrong>lambdaQuery()
                        .eq(UserWrong::getUserId, userId).eq(UserWrong::getMastered, false)
                        .orderByDesc(UserWrong::getLastWrongAt))
                .stream().map(UserWrong::getQuestionId)
                .filter(id -> {
                    Question q = questionMapper.selectById(id);
                    return q != null && q.getStatus() == ContentStatus.PUBLISHED;
                }).toList();
    }

    @Transactional
    /** 手动取消掌握状态时同时清零连续答对次数，后续需重新连续答对两次。 */
    @Override
    public WrongDtos.WrongView setMastered(Long id, boolean mastered) {
        UserWrong wrong = requireOwned(id);
        wrong.setMastered(mastered);
        if (!mastered) wrong.setConsecutiveCorrect(0);
        wrong.setUpdatedAt(OffsetDateTime.now());
        wrongMapper.updateById(wrong);
        return view(wrong);
    }

    @Transactional
    @Override
    public void delete(Long id) {
        wrongMapper.deleteById(requireOwned(id));
    }

    private UserWrong requireOwned(Long id) {
        UserWrong wrong = wrongMapper.selectById(id);
        if (wrong == null) throw BusinessException.notFound("错题记录不存在");
        if (!wrong.getUserId().equals(SecurityUtils.currentUserId()))
            throw BusinessException.forbidden("无权操作该错题");
        return wrong;
    }

    private WrongDtos.WrongView view(UserWrong wrong) {
        Question question = contentService.requireQuestion(wrong.getQuestionId());
        return new WrongDtos.WrongView(wrong.getId(), contentService.publicQuestionView(question), wrong.getWrongCount(),
                wrong.getConsecutiveCorrect(), wrong.getMastered(), wrong.getLastWrongAt(), wrong.getLastAnsweredAt());
    }
}









