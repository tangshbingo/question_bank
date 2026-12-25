package com.bingo.answer.service.impl;

import com.bingo.answer.service.PracticeService;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.bingo.answer.dto.PracticeDtos;
import com.bingo.answer.entity.PracticeSession;
import com.bingo.answer.entity.UserAnswer;
import com.bingo.answer.mapper.PracticeSessionMapper;
import com.bingo.answer.mapper.UserAnswerMapper;
import com.bingo.collect.service.CollectionService;
import com.bingo.common.enums.ContentStatus;
import com.bingo.common.enums.PracticeMode;
import com.bingo.common.enums.PracticeStatus;
import com.bingo.common.enums.QuestionType;
import com.bingo.common.error.BusinessException;
import com.bingo.common.security.SecurityUtils;
import com.bingo.common.util.JsonUtils;
import com.bingo.question.dto.ContentDtos;
import com.bingo.question.entity.Question;
import com.bingo.question.mapper.QuestionMapper;
import com.bingo.question.service.ContentService;
import com.bingo.question.service.QuestionGradingService;
import com.bingo.study.service.StudyService;
import com.bingo.wrong.service.WrongService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

/**
 * 练习会话的创建、断点恢复、逐题提交和即时反馈。开练时固化题目顺序，提交时锁定会话行，保证同一进度不会被并发重复提交。
 *
 * @author tangsh
 * @since 2026-12-24
 */
@Service
public class PracticeServiceImpl implements PracticeService {
    /** 练习服务运行日志；只记录会话、题目和结果标识，不记录用户答案明文。 */
    private static final Logger log = LoggerFactory.getLogger(PracticeService.class);

    private final PracticeSessionMapper sessionMapper;
    private final UserAnswerMapper answerMapper;
    private final QuestionMapper questionMapper;
    private final ContentService contentService;
    private final QuestionGradingService gradingService;
    private final WrongService wrongService;
    private final CollectionService collectionService;
    private final StudyService studyService;
    private final JsonUtils json;

    public PracticeServiceImpl(PracticeSessionMapper sessionMapper, UserAnswerMapper answerMapper,
                           QuestionMapper questionMapper, ContentService contentService,
                           QuestionGradingService gradingService, WrongService wrongService,
                           CollectionService collectionService, StudyService studyService, JsonUtils json) {
        this.sessionMapper = sessionMapper;
        this.answerMapper = answerMapper;
        this.questionMapper = questionMapper;
        this.contentService = contentService;
        this.gradingService = gradingService;
        this.wrongService = wrongService;
        this.collectionService = collectionService;
        this.studyService = studyService;
        this.json = json;
    }

    @Transactional
    @Override
    public PracticeDtos.SessionView start(PracticeDtos.StartRequest request) {
        Long userId = SecurityUtils.currentUserId();
        List<Long> ids = selectQuestionIds(userId, request);
        if (ids.isEmpty()) throw BusinessException.conflict("当前条件下没有可练习的题目");
        PracticeSession session = new PracticeSession();
        session.setUserId(userId);
        session.setMode(request.mode());
        session.setBankId(request.bankId());
        session.setCategoryId(request.categoryId());
        session.setStatus(PracticeStatus.ACTIVE);
        // 开练时把题目顺序写入会话，后续恢复或继续学习都不再重新抽题。
        session.setQuestionIds(json.write(ids));
        session.setCurrentIndex(0);
        session.setTotal(ids.size());
        session.setAnsweredCount(0);
        session.setCorrectCount(0);
        session.setStartedAt(OffsetDateTime.now());
        session.setLastActiveAt(session.getStartedAt());
        sessionMapper.insert(session);
        log.info("Practice session started sessionId={} userId={} mode={} total={}", session.getId(), userId, request.mode(), ids.size());
        return view(session);
    }

    @Override

    public PracticeDtos.SessionView get(Long id) {
        PracticeSession session = requireOwned(id);
        return view(session);
    }

    @Transactional
    @Override
    public PracticeDtos.Feedback submit(Long sessionId, PracticeDtos.SubmitRequest request) {
        // 锁定会话行，避免双击提交或并发请求把同一道题重复记入答题记录。
        PracticeSession session = sessionMapper.selectByIdForUpdate(sessionId);
        if (session == null) throw BusinessException.notFound("练习不存在");
        if (!session.getUserId().equals(SecurityUtils.currentUserId()))
            throw BusinessException.forbidden("无权操作该练习");
        if (session.getStatus() != PracticeStatus.ACTIVE) throw BusinessException.conflict("练习已结束");
        List<Long> ids = json.longList(session.getQuestionIds());
        if (session.getCurrentIndex() >= ids.size()) throw BusinessException.conflict("练习已经完成");
        // 只接受当前下标对应的题目，客户端不能跳题或回放已提交步骤。
        Long expected = ids.get(session.getCurrentIndex());
        if (!expected.equals(request.questionId())) throw BusinessException.conflict("提交的题目与当前进度不一致");
        Question question = contentService.requireQuestion(expected);
        if (question.getStatus() == ContentStatus.DRAFT) throw BusinessException.conflict("题目当前不可作答");

        Set<String> normalized = gradingService.normalize(request.selectedKeys());
        if (normalized.isEmpty()) throw BusinessException.badRequest("请选择答案");
        Set<String> allowed = Set.copyOf(gradingService.optionKeys(expected));
        if (!allowed.containsAll(normalized)) throw BusinessException.badRequest("答案包含不存在的选项");
        if ((question.getType() == QuestionType.SINGLE || question.getType() == QuestionType.JUDGE) && normalized.size() != 1) {
            throw BusinessException.badRequest("该题型只能选择一个选项");
        }
        QuestionGradingService.Grade grade = gradingService.grade(expected, new ArrayList<>(normalized));
        // 用时由服务端根据相邻两次进度更新时间计算，并限制单题最多计入 10 分钟。
        OffsetDateTime now = OffsetDateTime.now();
        int elapsed = (int) Math.max(0, Math.min(600, Duration.between(session.getLastActiveAt(), now).toSeconds()));

        UserAnswer answer = new UserAnswer();
        answer.setUserId(session.getUserId());
        answer.setQuestionId(expected);
        answer.setSessionId(sessionId);
        answer.setSelectedKeys(json.write(new ArrayList<>(normalized)));
        answer.setCorrectKeys(json.write(grade.correctKeys()));
        answer.setIsCorrect(grade.correct());
        answer.setElapsedSeconds(elapsed);
        answer.setAnsweredAt(now);
        answerMapper.insert(answer);

        // 判分结果同步驱动错题掌握状态和当日学习统计；这些写入与答题记录处于同一事务。
        wrongService.recordOutcome(session.getUserId(), expected, grade.correct());
        studyService.recordPractice(session.getUserId(), question.getBankId(), grade.correct(), elapsed);

        session.setCurrentIndex(session.getCurrentIndex() + 1);
        session.setAnsweredCount(session.getAnsweredCount() + 1);
        session.setCorrectCount(session.getCorrectCount() + (grade.correct() ? 1 : 0));
        session.setLastActiveAt(now);
        boolean complete = session.getCurrentIndex() >= session.getTotal();
        if (complete) {
            session.setStatus(PracticeStatus.COMPLETED);
            session.setFinishedAt(now);
        }
        sessionMapper.updateById(session);
        log.debug("Practice answer submitted sessionId={} userId={} questionId={} correct={} elapsedSeconds={}",
                sessionId, session.getUserId(), expected, grade.correct(), elapsed);
        if (complete) {
            log.info("Practice session completed sessionId={} userId={} answered={} correct={}", sessionId,
                    session.getUserId(), session.getAnsweredCount(), session.getCorrectCount());
        }

        ContentDtos.QuestionPublicView next = complete ? null
                : contentService.publicQuestionView(contentService.requireQuestion(ids.get(session.getCurrentIndex())));
        return new PracticeDtos.Feedback(expected, grade.correct(), grade.correctKeys(), question.getAnalysis(), complete, next);
    }

    @Transactional
    @Override
    public PracticeDtos.SessionView finish(Long id) {
        PracticeSession session = sessionMapper.selectByIdForUpdate(id);
        if (session == null) throw BusinessException.notFound("练习不存在");
        if (!session.getUserId().equals(SecurityUtils.currentUserId()))
            throw BusinessException.forbidden("无权操作该练习");
        if (session.getStatus() == PracticeStatus.ACTIVE) {
            session.setStatus(PracticeStatus.COMPLETED);
            session.setFinishedAt(OffsetDateTime.now());
            session.setLastActiveAt(session.getFinishedAt());
            sessionMapper.updateById(session);
        }
        return view(session);
    }

    private List<Long> selectQuestionIds(Long userId, PracticeDtos.StartRequest request) {
        int limit = request.count() == null ? 20 : request.count();
        List<Long> ids;
        if (request.mode() == PracticeMode.WRONG) {
            ids = new ArrayList<>(wrongService.activeQuestionIds(userId));
            ids = filterByIds(ids, request.bankId(), request.categoryId());
        } else if (request.mode() == PracticeMode.COLLECT) {
            ids = new ArrayList<>(collectionService.collectedQuestionIds(userId));
            ids = filterByIds(ids, request.bankId(), request.categoryId());
        } else {
            var query = Wrappers.<Question>lambdaQuery().eq(Question::getStatus, ContentStatus.PUBLISHED)
                    .eq(request.bankId() != null, Question::getBankId, request.bankId())
                    .eq(request.categoryId() != null, Question::getCategoryId, request.categoryId())
                    .last("ORDER BY CASE type WHEN 'JUDGE' THEN 1 WHEN 'SINGLE' THEN 2 WHEN 'MULTIPLE' THEN 3 ELSE 4 END, id ASC");
            ids = new ArrayList<>(questionMapper.selectList(query).stream().map(Question::getId).toList());
        }
        // 随机练习只在开始时打乱一次；顺序练习未指定 count 时返回当前筛选下全部题目。
        if (request.mode() == PracticeMode.RANDOM) Collections.shuffle(ids);
        if (request.mode() == PracticeMode.SEQUENTIAL && request.count() == null) limit = ids.size();
        return ids.stream().limit(Math.max(0, limit)).toList();
    }

    private List<Long> filterByIds(List<Long> ids, Long bankId, Long categoryId) {
        if (bankId == null && categoryId == null) return ids;
        return ids.stream().filter(id -> {
            Question q = questionMapper.selectById(id);
            return q != null && (bankId == null || bankId.equals(q.getBankId()))
                    && (categoryId == null || categoryId.equals(q.getCategoryId()));
        }).toList();
    }

    private PracticeSession requireOwned(Long id) {
        PracticeSession session = sessionMapper.selectById(id);
        if (session == null) throw BusinessException.notFound("练习不存在");
        if (!session.getUserId().equals(SecurityUtils.currentUserId()))
            throw BusinessException.forbidden("无权访问该练习");
        return session;
    }

    private PracticeDtos.SessionView view(PracticeSession session) {
        List<Long> ids = json.longList(session.getQuestionIds());
        ContentDtos.QuestionPublicView current = null;
        if (session.getStatus() == PracticeStatus.ACTIVE && session.getCurrentIndex() < ids.size()) {
            current = contentService.publicQuestionView(contentService.requireQuestion(ids.get(session.getCurrentIndex())));
        }
        return new PracticeDtos.SessionView(session.getId(), session.getMode(), session.getStatus(), session.getBankId(),
                session.getCategoryId(), session.getTotal(), session.getCurrentIndex(), session.getAnsweredCount(),
                session.getCorrectCount(), session.getStartedAt(), session.getLastActiveAt(), current);
    }
}















