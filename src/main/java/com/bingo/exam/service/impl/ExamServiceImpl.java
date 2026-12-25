package com.bingo.exam.service.impl;

import com.bingo.exam.service.ExamService;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.bingo.collect.store.UserCollectionStore;
import com.bingo.common.api.PageResponse;
import com.bingo.common.enums.ContentStatus;
import com.bingo.common.enums.ExamKind;
import com.bingo.common.enums.ExamStatus;
import com.bingo.common.enums.QuestionType;
import com.bingo.common.error.BusinessException;
import com.bingo.common.security.SecurityUtils;
import com.bingo.common.util.JsonUtils;
import com.bingo.exam.dto.ExamDtos;
import com.bingo.exam.entity.ExamAnswer;
import com.bingo.exam.entity.ExamPaper;
import com.bingo.exam.entity.ExamPaperQuestion;
import com.bingo.exam.entity.ExamRecord;
import com.bingo.exam.mapper.ExamAnswerMapper;
import com.bingo.exam.mapper.ExamPaperMapper;
import com.bingo.exam.mapper.ExamPaperQuestionMapper;
import com.bingo.exam.mapper.ExamRecordMapper;
import com.bingo.question.entity.Question;
import com.bingo.question.mapper.QuestionMapper;
import com.bingo.question.service.ContentService;
import com.bingo.question.service.QuestionGradingService;
import com.bingo.study.service.StudyService;
import com.bingo.wrong.service.WrongService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.*;

/**
 * 试卷维护、开考快照、答案保存、交卷评分和成绩报告。随机卷在开考时抽题并写入 exam_answer；服务端截止时间、行锁和条件状态共同保证超时交卷及重复交卷的幂等性。
 *
 * @author tangsh
 * @since 2026-12-24
 */
@Service
public class ExamServiceImpl implements ExamService {
    /** 考试服务运行日志；记录考试状态流转和成绩摘要，不记录用户答案和正确键。 */
    private static final Logger log = LoggerFactory.getLogger(ExamService.class);

    private final ExamPaperMapper paperMapper;
    private final ExamPaperQuestionMapper paperQuestionMapper;
    private final ExamRecordMapper recordMapper;
    private final ExamAnswerMapper answerMapper;
    private final QuestionMapper questionMapper;
    private final ContentService contentService;
    private final QuestionGradingService gradingService;
    private final WrongService wrongService;
    private final StudyService studyService;
    private final JsonUtils json;
    private final UserCollectionStore collectionStore;

    public ExamServiceImpl(ExamPaperMapper paperMapper, ExamPaperQuestionMapper paperQuestionMapper,
                       ExamRecordMapper recordMapper, ExamAnswerMapper answerMapper, QuestionMapper questionMapper,
                       ContentService contentService, QuestionGradingService gradingService, WrongService wrongService,
                       StudyService studyService, JsonUtils json, UserCollectionStore collectionStore) {
        this.paperMapper = paperMapper;
        this.paperQuestionMapper = paperQuestionMapper;
        this.recordMapper = recordMapper;
        this.answerMapper = answerMapper;
        this.questionMapper = questionMapper;
        this.contentService = contentService;
        this.gradingService = gradingService;
        this.wrongService = wrongService;
        this.studyService = studyService;
        this.json = json;
        this.collectionStore = collectionStore;
    }

    @Override

    public PageResponse<ExamDtos.PaperSummary> publicPapers(long page, long size) {
        Page<ExamPaper> result = paperMapper.selectPage(page(page, size), Wrappers.<ExamPaper>lambdaQuery()
                .eq(ExamPaper::getStatus, ContentStatus.PUBLISHED).orderByDesc(ExamPaper::getId));
        return PageResponse.of(result.getRecords().stream().map(this::summary).toList(),
                result.getTotal(), result.getCurrent(), result.getSize());
    }

    @Override

    public ExamDtos.PaperSummary publicPaper(Long id) {
        ExamPaper paper = paperMapper.selectById(id);
        if (paper == null || paper.getStatus() != ContentStatus.PUBLISHED)
            throw BusinessException.notFound("试卷不存在或未发布");
        return summary(paper);
    }

    @Override

    public PageResponse<ExamDtos.PaperSummary> adminPapers(long page, long size) {
        Page<ExamPaper> result = paperMapper.selectPage(page(page, size),
                Wrappers.<ExamPaper>lambdaQuery().orderByDesc(ExamPaper::getId));
        return PageResponse.of(result.getRecords().stream().map(this::summary).toList(),
                result.getTotal(), result.getCurrent(), result.getSize());
    }

    @Override

    public ExamDtos.PaperAdminView adminPaper(Long id) {
        ExamPaper paper = requirePaper(id);
        List<ExamDtos.PaperQuestionAdminView> questions = paperQuestions(id).stream()
                .map(pq -> new ExamDtos.PaperQuestionAdminView(pq.getQuestionId(), pq.getScore(), pq.getSortOrder(),
                        contentService.adminQuestion(pq.getQuestionId()))).toList();
        ExamDtos.RandomRuleInput rule = paper.getRandomRule() == null ? null
                : json.read(paper.getRandomRule(), ExamDtos.RandomRuleInput.class);
        return new ExamDtos.PaperAdminView(summary(paper), rule, questions);
    }

    @Transactional
    @Override
    public ExamDtos.PaperAdminView createPaper(ExamDtos.PaperRequest request) {
        ExamPaper paper = new ExamPaper();
        paper.setStatus(ContentStatus.DRAFT);
        paper.setCreatedBy(SecurityUtils.currentUserId());
        applyPaper(paper, request);
        OffsetDateTime now = OffsetDateTime.now();
        paper.setCreatedAt(now);
        paper.setUpdatedAt(now);
        paperMapper.insert(paper);
        savePaperQuestions(paper, request);
        log.info("Exam paper created paperId={} kind={} questionCount={} totalScore={}", paper.getId(),
                paper.getKind(), paper.getQuestionCount(), paper.getTotalScore());
        return adminPaper(paper.getId());
    }

    @Transactional
    @Override
    public ExamDtos.PaperAdminView updatePaper(Long id, ExamDtos.PaperRequest request) {
        ExamPaper paper = requirePaper(id);
        if (paper.getStatus() != ContentStatus.DRAFT) throw BusinessException.conflict("只有草稿试卷可以修改");
        applyPaper(paper, request);
        paper.setUpdatedAt(OffsetDateTime.now());
        paperMapper.updateById(paper);
        paperQuestionMapper.delete(Wrappers.<ExamPaperQuestion>lambdaQuery().eq(ExamPaperQuestion::getPaperId, id));
        savePaperQuestions(paper, request);
        return adminPaper(id);
    }

    @Transactional
    @Override
    public ExamDtos.PaperSummary updatePaperStatus(Long id, ContentStatus status) {
        ExamPaper paper = requirePaper(id);
        if (status == ContentStatus.PUBLISHED) {
            if (paper.getStatus() != ContentStatus.DRAFT) throw BusinessException.conflict("只有草稿试卷可以发布");
            if (paper.getQuestionCount() == 0) throw BusinessException.conflict("试卷没有题目，无法发布");
            validateRandomPool(paper);
        } else if (status == ContentStatus.ARCHIVED) {
            if (paper.getStatus() == ContentStatus.DRAFT) throw BusinessException.conflict("草稿试卷无需归档");
        } else if (paper.getStatus() != ContentStatus.DRAFT) {
            throw BusinessException.conflict("已发布试卷不能退回草稿");
        }
        paper.setStatus(status);
        paper.setUpdatedAt(OffsetDateTime.now());
        paperMapper.updateById(paper);
        return summary(paper);
    }

    @Transactional
    @Override
    public void deletePaper(Long id) {
        ExamPaper paper = requirePaper(id);
        if (paper.getStatus() != ContentStatus.DRAFT) throw BusinessException.conflict("只有草稿试卷可以删除");
        paperMapper.deleteById(id);
    }

    @Transactional
    @Override
    public ExamDtos.ExamSessionView start(Long paperId) {
        ExamPaper paper = paperMapper.selectById(paperId);
        if (paper == null || paper.getStatus() != ContentStatus.PUBLISHED)
            throw BusinessException.notFound("试卷不存在或未发布");
        Long userId = SecurityUtils.currentUserId();
        // 先锁定并复用进行中的考试；若已过期则先结算旧记录，再允许创建新的重考记录。
        ExamRecord existing = recordMapper.selectOne(Wrappers.<ExamRecord>lambdaQuery()
                .eq(ExamRecord::getUserId, userId).eq(ExamRecord::getPaperId, paperId)
                .eq(ExamRecord::getStatus, ExamStatus.IN_PROGRESS).last("LIMIT 1 FOR UPDATE"));
        if (existing != null) {
            if (existing.getDeadlineAt().isAfter(OffsetDateTime.now())) return sessionView(existing);
            gradeRecord(existing, true);
        }

        // 固定卷复制配置题目，随机卷在此刻完成抽题；两者都会固化为本次考试的答题明细。
        List<QuestionScore> selected = materializeQuestions(paper);
        OffsetDateTime now = OffsetDateTime.now();
        ExamRecord record = new ExamRecord();
        record.setUserId(userId);
        record.setPaperId(paper.getId());
        record.setPaperTitle(paper.getTitle());
        record.setKind(paper.getKind());
        record.setStatus(ExamStatus.IN_PROGRESS);
        record.setStartedAt(now);
        record.setDeadlineAt(now.plusMinutes(paper.getDurationMinutes()));
        record.setTotalScore(paper.getTotalScore());
        record.setEarnedScore(BigDecimal.ZERO);
        record.setPassScore(paper.getPassScore());
        record.setCorrectCount(0);
        record.setQuestionCount(selected.size());
        record.setCreatedAt(now);
        record.setUpdatedAt(now);
        record.setVersion(0);
        recordMapper.insert(record);
        int position = 1;
        for (QuestionScore item : selected) {
            ExamAnswer answer = new ExamAnswer();
            answer.setExamRecordId(record.getId());
            answer.setQuestionId(item.questionId());
            answer.setPosition(position++);
            answer.setFullScore(item.score());
            answer.setSelectedKeys("[]");
            answer.setEarnedScore(BigDecimal.ZERO);
            answerMapper.insert(answer);
        }
        log.info("Exam started recordId={} userId={} paperId={} kind={} questionCount={} deadlineAt={}",
                record.getId(), userId, paperId, paper.getKind(), selected.size(), record.getDeadlineAt());
        return sessionView(record);
    }

    @Transactional
    @Override
    public ExamDtos.ExamSessionView getSession(Long recordId) {
        ExamRecord record = requireOwnedRecord(recordId);
        if (record.getStatus() == ExamStatus.IN_PROGRESS && !record.getDeadlineAt().isAfter(OffsetDateTime.now())) {
            record = recordMapper.selectByIdForUpdate(recordId);
            if (record != null && record.getStatus() == ExamStatus.IN_PROGRESS) gradeRecord(record, true);
        }
        return sessionView(record);
    }

    @Transactional
    @Override
    public ExamDtos.ExamSessionView saveAnswer(Long recordId, ExamDtos.SaveAnswerRequest request) {
        // 行锁保证保存答案与超时交卷不会同时修改同一场考试。
        ExamRecord record = recordMapper.selectByIdForUpdate(recordId);
        if (record == null) throw BusinessException.notFound("考试记录不存在");
        if (!record.getUserId().equals(SecurityUtils.currentUserId()))
            throw BusinessException.forbidden("无权操作该考试");
        if (record.getStatus() == ExamStatus.GRADED) return sessionView(record);
        // 截止时间由服务端判断，客户端即使继续提交也只会触发自动交卷。
        if (!record.getDeadlineAt().isAfter(OffsetDateTime.now())) {
            gradeRecord(record, true);
            return sessionView(record);
        }
        ExamAnswer answer = answerMapper.selectOne(Wrappers.<ExamAnswer>lambdaQuery()
                .eq(ExamAnswer::getExamRecordId, recordId).eq(ExamAnswer::getQuestionId, request.questionId()));
        if (answer == null) throw BusinessException.badRequest("题目不属于本次考试");
        Question question = contentService.requireQuestion(answer.getQuestionId());
        Set<String> normalized = gradingService.normalize(request.selectedKeys());
        if (!Set.copyOf(gradingService.optionKeys(answer.getQuestionId())).containsAll(normalized)) {
            throw BusinessException.badRequest("答案包含不存在的选项");
        }
        if ((question.getType() == QuestionType.SINGLE || question.getType() == QuestionType.JUDGE) && normalized.size() > 1) {
            throw BusinessException.badRequest("该题型只能选择一个选项");
        }
        answer.setSelectedKeys(json.write(new ArrayList<>(normalized)));
        answer.setAnsweredAt(normalized.isEmpty() ? null : OffsetDateTime.now());
        answerMapper.updateById(answer);
        log.debug("Exam answer saved recordId={} userId={} questionId={} answered={}", recordId,
                record.getUserId(), request.questionId(), !normalized.isEmpty());
        return sessionView(record);
    }

    @Transactional
    @Override
    public ExamDtos.ExamReport submit(Long recordId) {
        ExamRecord record = recordMapper.selectByIdForUpdate(recordId);
        if (record == null) throw BusinessException.notFound("考试记录不存在");
        if (!record.getUserId().equals(SecurityUtils.currentUserId()))
            throw BusinessException.forbidden("无权操作该考试");
        // 已评分记录直接返回同一份报告，重复交卷不会重复计分或增加错题次数。
        if (record.getStatus() == ExamStatus.GRADED) return report(record);
        gradeRecord(record, false);
        return report(record);
    }

    @Transactional
    @Override
    public ExamDtos.ExamReport getReport(Long recordId) {
        ExamRecord record = requireOwnedRecord(recordId);
        if (record.getStatus() == ExamStatus.IN_PROGRESS) {
            if (record.getDeadlineAt().isAfter(OffsetDateTime.now())) throw BusinessException.conflict("考试尚未交卷");
            record = recordMapper.selectByIdForUpdate(recordId);
            gradeRecord(record, true);
        }
        return report(record);
    }

    /**
     * 每 30 秒兜底扫描一次过期考试。
     * 用户主动交卷或读取过期记录时也会即时结算，因此定时任务只负责无人访问的记录。
     */
    @Scheduled(fixedDelay = 30_000, initialDelay = 30_000)
    @Transactional
    @Override
    public void autoGradeExpired() {
        List<ExamRecord> expired = recordMapper.selectList(Wrappers.<ExamRecord>lambdaQuery()
                .eq(ExamRecord::getStatus, ExamStatus.IN_PROGRESS)
                .lt(ExamRecord::getDeadlineAt, OffsetDateTime.now())
                .orderByAsc(ExamRecord::getDeadlineAt).last("LIMIT 100"));
        if (!expired.isEmpty()) log.info("Exam timeout scan found {} expired records", expired.size());
        for (ExamRecord candidate : expired) {
            ExamRecord locked = recordMapper.selectByIdForUpdate(candidate.getId());
            if (locked != null && locked.getStatus() == ExamStatus.IN_PROGRESS) gradeRecord(locked, true);
        }
    }

    private void gradeRecord(ExamRecord record, boolean timedOut) {
        if (record.getStatus() == ExamStatus.GRADED) return;
        // 评分以开考时固化的 exam_answer 明细为准，未作答的题目同样按错误处理。
        List<ExamAnswer> answers = answers(record.getId());
        OffsetDateTime now = OffsetDateTime.now();
        int maxDuration = (int) Duration.between(record.getStartedAt(), record.getDeadlineAt()).toSeconds();
        int duration = (int) Math.max(0, Math.min(maxDuration, Duration.between(record.getStartedAt(), now).toSeconds()));
        if (timedOut) duration = maxDuration;
        BigDecimal earned = BigDecimal.ZERO;
        int correctCount = 0;
        List<StudyService.Outcome> outcomes = new ArrayList<>();
        for (ExamAnswer answer : answers) {
            Question question = contentService.requireQuestion(answer.getQuestionId());
            List<String> selected = json.stringList(answer.getSelectedKeys());
            QuestionGradingService.Grade grade = gradingService.grade(question.getId(), selected);
            answer.setCorrectKeys(json.write(grade.correctKeys()));
            answer.setIsCorrect(grade.correct());
            answer.setEarnedScore(grade.correct() ? answer.getFullScore() : BigDecimal.ZERO);
            answerMapper.updateById(answer);
            if (grade.correct()) {
                earned = earned.add(answer.getFullScore());
                correctCount++;
            }
            // 考试结果同样更新错题掌握状态，并先收集为统计聚合结果，避免逐题产生多余汇总行。
            wrongService.recordOutcome(record.getUserId(), question.getId(), grade.correct());
            outcomes.add(new StudyService.Outcome(question.getId(), question.getBankId(), grade.correct()));
        }
        record.setEarnedScore(earned);
        record.setCorrectCount(correctCount);
        record.setPassed(earned.compareTo(record.getPassScore()) >= 0);
        record.setStatus(ExamStatus.GRADED);
        record.setSubmittedAt(now);
        record.setDurationSeconds(duration);
        record.setUpdatedAt(now);
        recordMapper.updateById(record);
        studyService.recordExam(record.getUserId(), outcomes, duration);
        log.info("Exam graded recordId={} userId={} score={}/{} passed={} correct={}/{} timedOut={}",
                record.getId(), record.getUserId(), earned, record.getTotalScore(), record.getPassed(),
                correctCount, record.getQuestionCount(), timedOut);
    }

    private ExamDtos.ExamReport report(ExamRecord record) {
        List<ExamDtos.ExamAnswerReview> reviews = new ArrayList<>();
        List<Long> collectedIds = collectionStore.getCollectedIds(record.getUserId());
        for (ExamAnswer answer : answers(record.getId())) {
            Question question = contentService.requireQuestion(answer.getQuestionId());
            reviews.add(new ExamDtos.ExamAnswerReview(question.getId(), answer.getPosition(), question.getType(),
                    question.getStem(), contentService.publicOptions(question.getId()), json.stringList(answer.getSelectedKeys()),
                    json.stringList(answer.getCorrectKeys()), Boolean.TRUE.equals(answer.getIsCorrect()), answer.getEarnedScore(),
                    answer.getFullScore(), question.getAnalysis(), collectedIds.contains(question.getId())));
        }
        double accuracy = record.getQuestionCount() == 0 ? 0
                : Math.round(record.getCorrectCount() * 10000.0 / record.getQuestionCount()) / 100.0;
        return new ExamDtos.ExamReport(record.getId(), record.getPaperId(), record.getPaperTitle(), record.getKind(),
                record.getStatus(), record.getStartedAt(), record.getSubmittedAt(), record.getDurationSeconds(),
                record.getTotalScore(), record.getEarnedScore(), record.getPassScore(), Boolean.TRUE.equals(record.getPassed()),
                record.getCorrectCount(), record.getQuestionCount(), accuracy, reviews);
    }

    /**
     * 组装进行中或已评分会话；交卷前只返回题目和用户已保存答案，不泄露正确键。
     */
    private ExamDtos.ExamSessionView sessionView(ExamRecord record) {
        List<ExamDtos.ExamQuestionView> questions = new ArrayList<>();
        List<Long> collectedIds = collectionStore.getCollectedIds(record.getUserId());
        for (ExamAnswer answer : answers(record.getId())) {
            Question question = contentService.requireQuestion(answer.getQuestionId());
            questions.add(new ExamDtos.ExamQuestionView(question.getId(), answer.getPosition(), question.getType(),
                    question.getStem(), question.getDifficulty(), contentService.publicOptions(question.getId()),
                    answer.getFullScore(), json.stringList(answer.getSelectedKeys()),
                    collectedIds.contains(question.getId())));
        }
        long remaining = Math.max(0, Duration.between(OffsetDateTime.now(), record.getDeadlineAt()).toSeconds());
        return new ExamDtos.ExamSessionView(record.getId(), record.getPaperId(), record.getPaperTitle(), record.getStatus(),
                record.getStartedAt(), record.getDeadlineAt(), remaining, record.getTotalScore(), record.getEarnedScore(), questions);
    }

    private List<QuestionScore> materializeQuestions(ExamPaper paper) {
        if (paper.getKind() == ExamKind.FIXED) {
            List<QuestionScore> result = new ArrayList<>();
            for (ExamPaperQuestion pq : paperQuestions(paper.getId())) {
                Question question = questionMapper.selectById(pq.getQuestionId());
                if (question == null || question.getStatus() != ContentStatus.PUBLISHED) {
                    throw BusinessException.conflict("试卷包含未发布或已归档题目，无法开考");
                }
                result.add(new QuestionScore(question.getId(), pq.getScore()));
            }
            if (result.isEmpty()) throw BusinessException.conflict("试卷没有题目");
            return result;
        }
        ExamDtos.RandomRuleInput rule = json.read(paper.getRandomRule(), ExamDtos.RandomRuleInput.class);
        List<QuestionScore> result = new ArrayList<>();
        for (Map.Entry<QuestionType, Integer> entry : rule.typeCounts().entrySet()) {
            List<Question> pool = questionMapper.selectList(Wrappers.<Question>lambdaQuery()
                    .eq(Question::getStatus, ContentStatus.PUBLISHED)
                    .eq(paper.getBankId() != null, Question::getBankId, paper.getBankId())
                    .eq(Question::getType, entry.getKey())
                    .eq(rule.difficulty() != null, Question::getDifficulty, rule.difficulty())
                    .orderByAsc(Question::getId));
            if (pool.size() < entry.getValue()) {
                throw BusinessException.conflict("题型 " + entry.getKey() + " 的可用题目不足，需要 " + entry.getValue() + " 道");
            }
            List<Question> copy = new ArrayList<>(pool);
            Collections.shuffle(copy);
            copy.stream().limit(entry.getValue()).forEach(q -> result.add(new QuestionScore(q.getId(), rule.scorePerQuestion())));
        }
        return result;
    }

    private void applyPaper(ExamPaper paper, ExamDtos.PaperRequest request) {
        paper.setTitle(request.title().trim());
        paper.setDescription(request.description());
        paper.setKind(request.kind());
        paper.setBankId(request.bankId());
        paper.setDurationMinutes(request.durationMinutes());
        if (request.kind() == ExamKind.FIXED) {
            if (request.questions() == null || request.questions().isEmpty())
                throw BusinessException.badRequest("固定试卷至少需要一道题");
            if (request.randomRule() != null) throw BusinessException.badRequest("固定试卷不能设置随机规则");
            Set<Integer> orders = new HashSet<>();
            for (int i = 0; i < request.questions().size(); i++) {
                int order = request.questions().get(i).sortOrder() == null ? i + 1 : request.questions().get(i).sortOrder();
                if (order <= 0 || !orders.add(order))
                    throw BusinessException.badRequest("试卷题目顺序必须为不重复的正整数");
            }
            BigDecimal total = request.questions().stream().map(ExamDtos.PaperQuestionInput::score).reduce(BigDecimal.ZERO, BigDecimal::add);
            paper.setRandomRule(null);
            paper.setQuestionCount(request.questions().size());
            paper.setTotalScore(total);
        } else {
            if (request.randomRule() == null) throw BusinessException.badRequest("随机试卷必须设置随机规则");
            if (request.questions() != null && !request.questions().isEmpty())
                throw BusinessException.badRequest("随机试卷不能设置固定题目");
            int count = request.randomRule().typeCounts().values().stream().filter(v -> v != null && v > 0).mapToInt(Integer::intValue).sum();
            if (count <= 0 || request.randomRule().typeCounts().values().stream().anyMatch(v -> v == null || v <= 0)) {
                throw BusinessException.badRequest("随机规则题量必须为正数");
            }
            paper.setRandomRule(json.write(request.randomRule()));
            paper.setQuestionCount(count);
            paper.setTotalScore(request.randomRule().scorePerQuestion().multiply(BigDecimal.valueOf(count)));
        }
        if (request.passScore().compareTo(paper.getTotalScore()) > 0)
            throw BusinessException.badRequest("及格分不能高于总分");
        paper.setPassScore(request.passScore());
    }

    private void savePaperQuestions(ExamPaper paper, ExamDtos.PaperRequest request) {
        if (paper.getKind() != ExamKind.FIXED) return;
        Set<Long> seen = new HashSet<>();
        int order = 1;
        for (ExamDtos.PaperQuestionInput input : request.questions()) {
            if (!seen.add(input.questionId())) throw BusinessException.badRequest("试卷题目不能重复");
            Question question = questionMapper.selectById(input.questionId());
            if (question == null || question.getStatus() != ContentStatus.PUBLISHED) {
                throw BusinessException.badRequest("试卷只能使用已发布题目: " + input.questionId());
            }
            ExamPaperQuestion pq = new ExamPaperQuestion();
            pq.setPaperId(paper.getId());
            pq.setQuestionId(input.questionId());
            pq.setScore(input.score());
            pq.setSortOrder(input.sortOrder() == null ? order : input.sortOrder());
            order++;
            paperQuestionMapper.insert(pq);
        }
    }

    /**
     * 发布随机卷前预检查各题型题池，尽量把题量不足提前暴露在后台配置阶段。
     */
    private void validateRandomPool(ExamPaper paper) {
        if (paper.getKind() != ExamKind.RANDOM) return;
        ExamDtos.RandomRuleInput rule = json.read(paper.getRandomRule(), ExamDtos.RandomRuleInput.class);
        for (Map.Entry<QuestionType, Integer> entry : rule.typeCounts().entrySet()) {
            Long available = questionMapper.selectCount(Wrappers.<Question>lambdaQuery()
                    .eq(Question::getStatus, ContentStatus.PUBLISHED)
                    .eq(paper.getBankId() != null, Question::getBankId, paper.getBankId())
                    .eq(Question::getType, entry.getKey())
                    .eq(rule.difficulty() != null, Question::getDifficulty, rule.difficulty()));
            if (available < entry.getValue())
                throw BusinessException.conflict("题型 " + entry.getKey() + " 的可用题目不足");
        }
    }

    private List<ExamPaperQuestion> paperQuestions(Long paperId) {
        return paperQuestionMapper.selectList(Wrappers.<ExamPaperQuestion>lambdaQuery()
                .eq(ExamPaperQuestion::getPaperId, paperId).orderByAsc(ExamPaperQuestion::getSortOrder));
    }

    private List<ExamAnswer> answers(Long recordId) {
        return answerMapper.selectList(Wrappers.<ExamAnswer>lambdaQuery()
                .eq(ExamAnswer::getExamRecordId, recordId).orderByAsc(ExamAnswer::getPosition));
    }

    private ExamRecord requireOwnedRecord(Long id) {
        ExamRecord record = recordMapper.selectById(id);
        if (record == null) throw BusinessException.notFound("考试记录不存在");
        if (!record.getUserId().equals(SecurityUtils.currentUserId()))
            throw BusinessException.forbidden("无权访问该考试");
        return record;
    }

    private ExamPaper requirePaper(Long id) {
        ExamPaper paper = paperMapper.selectById(id);
        if (paper == null) throw BusinessException.notFound("试卷不存在");
        return paper;
    }

    private ExamDtos.PaperSummary summary(ExamPaper paper) {
        return new ExamDtos.PaperSummary(paper.getId(), paper.getTitle(), paper.getDescription(), paper.getKind(),
                paper.getBankId(), paper.getDurationMinutes(), paper.getTotalScore(), paper.getPassScore(),
                paper.getQuestionCount(), paper.getStatus(), paper.getUpdatedAt());
    }

    private Page<ExamPaper> page(long page, long size) {
        return new Page<>(Math.max(1, page), Math.min(100, Math.max(1, size)));
    }

    private record QuestionScore(Long questionId, BigDecimal score) {
    }
}
























