package com.bingo.user.service.impl;

import com.bingo.user.service.UserService;
import com.bingo.user.service.AvatarStorageService;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.bingo.answer.dto.PracticeDtos;
import com.bingo.answer.entity.PracticeSession;
import com.bingo.answer.entity.UserAnswer;
import com.bingo.answer.mapper.PracticeSessionMapper;
import com.bingo.answer.mapper.UserAnswerMapper;
import com.bingo.collect.service.CollectionService;
import com.bingo.common.api.PageResponse;
import com.bingo.common.enums.ExamStatus;
import com.bingo.common.enums.PracticeMode;
import com.bingo.common.enums.PracticeStatus;
import com.bingo.common.error.BusinessException;
import com.bingo.common.security.SecurityUtils;
import com.bingo.common.util.JsonUtils;
import com.bingo.exam.dto.ExamDtos;
import com.bingo.exam.entity.ExamAnswer;
import com.bingo.exam.entity.ExamRecord;
import com.bingo.exam.mapper.ExamAnswerMapper;
import com.bingo.exam.mapper.ExamRecordMapper;
import com.bingo.question.service.ContentService;
import com.bingo.study.dto.HomeDtos;
import com.bingo.study.service.StudyService;
import com.bingo.user.dto.AuthDtos;
import com.bingo.user.entity.SysUser;
import com.bingo.user.mapper.SysUserMapper;
import com.bingo.wrong.service.WrongService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 个人资料、后台用户状态、首页聚合、答题历史和考试历史。首页的「继续学习」会比较最近活跃的练习与进行中的考试，选择更新时间更近的一项。
 *
 * @author tangsh
 * @since 2026-12-24
 */
@Service
public class UserServiceImpl implements UserService {
    private final SysUserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final StudyService studyService;
    private final WrongService wrongService;
    private final CollectionService collectionService;
    private final PracticeSessionMapper sessionMapper;
    private final UserAnswerMapper answerMapper;
    private final ExamRecordMapper examRecordMapper;
    private final ExamAnswerMapper examAnswerMapper;
    private final ContentService contentService;
    private final JsonUtils json;
    private final AvatarStorageService avatarStorageService;

    public UserServiceImpl(SysUserMapper userMapper, PasswordEncoder passwordEncoder, StudyService studyService,
                       WrongService wrongService, CollectionService collectionService,
                       PracticeSessionMapper sessionMapper, UserAnswerMapper answerMapper,
                       ExamRecordMapper examRecordMapper, ExamAnswerMapper examAnswerMapper,
                       ContentService contentService, JsonUtils json, AvatarStorageService avatarStorageService) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
        this.studyService = studyService;
        this.wrongService = wrongService;
        this.collectionService = collectionService;
        this.sessionMapper = sessionMapper;
        this.answerMapper = answerMapper;
        this.examRecordMapper = examRecordMapper;
        this.examAnswerMapper = examAnswerMapper;
        this.contentService = contentService;
        this.json = json;
        this.avatarStorageService = avatarStorageService;
    }

    @Override

    public AuthDtos.UserView me() {
        return view(requireUser(SecurityUtils.currentUserId()));
    }

    @Transactional
    @Override
    public AuthDtos.UserView updateProfile(AuthDtos.UpdateProfileRequest request) {
        SysUser user = requireUser(SecurityUtils.currentUserId());
        if (request.nickname() != null) {
            if (request.nickname().isBlank()) throw BusinessException.badRequest("昵称不能为空");
            user.setNickname(request.nickname().trim());
        }
        if (request.email() != null) user.setEmail(request.email().trim());
        if (request.phone() != null) user.setPhone(request.phone().trim());
        if (request.avatarUrl() != null) user.setAvatarUrl(request.avatarUrl().trim());
        user.setUpdatedAt(OffsetDateTime.now());
        userMapper.updateById(user);
        return view(user);
    }

    @Transactional
    @Override
    public AuthDtos.UserView updateAvatar(MultipartFile file) {
        SysUser user = requireUser(SecurityUtils.currentUserId());
        String oldAvatar = user.getAvatarUrl();
        String newAvatar = avatarStorageService.store(user.getId(), file);
        user.setAvatarUrl(newAvatar);
        user.setUpdatedAt(OffsetDateTime.now());
        try {
            userMapper.updateById(user);
        } catch (RuntimeException ex) {
            avatarStorageService.delete(newAvatar);
            throw ex;
        }
        avatarStorageService.delete(oldAvatar);
        return view(user);
    }
    @Transactional
    @Override
    public void changePassword(AuthDtos.ChangePasswordRequest request) {
        SysUser user = requireUser(SecurityUtils.currentUserId());
        if (!StringUtils.hasText(user.getPasswordHash())) {
            throw BusinessException.badRequest("当前账号未设置密码");
        }
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw BusinessException.badRequest("当前密码不正确");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        user.setUpdatedAt(OffsetDateTime.now());
        userMapper.updateById(user);
    }

    @Override

    public PageResponse<AuthDtos.UserView> adminUsers(String keyword, long page, long size) {
        LambdaQueryWrapper<SysUser> query = Wrappers.<SysUser>lambdaQuery()
                .and(StringUtils.hasText(keyword), q -> q.like(SysUser::getUsername, keyword)
                        .or().like(SysUser::getNickname, keyword))
                .orderByDesc(SysUser::getId);
        Page<SysUser> result = userMapper.selectPage(new Page<>(Math.max(1, page), Math.min(100, Math.max(1, size))), query);
        return PageResponse.of(result.getRecords().stream().map(UserService::view).toList(),
                result.getTotal(), result.getCurrent(), result.getSize());
    }

    @Transactional
    @Override
    public AuthDtos.UserView updateUserStatus(Long id, AuthDtos.UpdateUserStatusRequest request) {
        if (request.status() == null) throw BusinessException.badRequest("status 不能为空");
        if (id.equals(SecurityUtils.currentUserId()) && request.status().name().equals("DISABLED")) {
            throw BusinessException.conflict("不能停用当前管理员账号");
        }
        SysUser user = requireUser(id);
        user.setStatus(request.status());
        user.setUpdatedAt(OffsetDateTime.now());
        userMapper.updateById(user);
        return view(user);
    }

    @Override

    public HomeDtos.HomeResponse home() {
        Long userId = SecurityUtils.currentUserId();
        HomeDtos.StudySummary summary = studyService.summary(userId);
        HomeDtos.ContinueItem continueItem = continueLearning(userId);
        List<PracticeDtos.AnswerHistoryItem> recent = answerHistory(1, 5).records();
        return new HomeDtos.HomeResponse(summary, continueItem, wrongService.unmasteredCount(userId),
                collectionService.count(userId), recent);
    }

    @Override

    public HomeDtos.StudySummary studySummary() {
        return studyService.summary(SecurityUtils.currentUserId());
    }

    @Override

    public PageResponse<PracticeDtos.AnswerHistoryItem> answerHistory(long page, long size) {
        Page<UserAnswer> result = answerMapper.selectPage(new Page<>(Math.max(1, page), Math.min(100, Math.max(1, size))),
                Wrappers.<UserAnswer>lambdaQuery().eq(UserAnswer::getUserId, SecurityUtils.currentUserId())
                        .orderByDesc(UserAnswer::getAnsweredAt));
        List<PracticeDtos.AnswerHistoryItem> records = new ArrayList<>();
        for (UserAnswer answer : result.getRecords()) {
            var question = contentService.requireQuestion(answer.getQuestionId());
            records.add(new PracticeDtos.AnswerHistoryItem(answer.getId(), answer.getQuestionId(), question.getStem(),
                    question.getType(), parseKeys(answer.getSelectedKeys()), parseKeys(answer.getCorrectKeys()),
                    Boolean.TRUE.equals(answer.getIsCorrect()), answer.getAnsweredAt()));
        }
        return PageResponse.of(records, result.getTotal(), result.getCurrent(), result.getSize());
    }

    @Override

    public PageResponse<ExamDtos.ExamRecordSummary> examHistory(long page, long size) {
        Page<ExamRecord> result = examRecordMapper.selectPage(new Page<>(Math.max(1, page), Math.min(100, Math.max(1, size))),
                Wrappers.<ExamRecord>lambdaQuery().eq(ExamRecord::getUserId, SecurityUtils.currentUserId())
                        .orderByDesc(ExamRecord::getStartedAt));
        return PageResponse.of(result.getRecords().stream().map(r -> new ExamDtos.ExamRecordSummary(r.getId(), r.getPaperId(),
                        r.getPaperTitle(), r.getKind(), r.getStatus(), r.getStartedAt(), r.getSubmittedAt(), r.getTotalScore(),
                        r.getEarnedScore(), r.getPassScore(), r.getPassed(), r.getDurationSeconds())).toList(),
                result.getTotal(), result.getCurrent(), result.getSize());
    }

    /**
     * 取最近活跃的未完成练习和进行中的考试，按更新时间决定首页继续学习入口。
     */
    private HomeDtos.ContinueItem continueLearning(Long userId) {
        PracticeSession practice = sessionMapper.selectOne(Wrappers.<PracticeSession>lambdaQuery()
                .eq(PracticeSession::getUserId, userId).eq(PracticeSession::getStatus, PracticeStatus.ACTIVE)
                .orderByDesc(PracticeSession::getLastActiveAt).last("LIMIT 1"));
        ExamRecord exam = examRecordMapper.selectOne(Wrappers.<ExamRecord>lambdaQuery()
                .eq(ExamRecord::getUserId, userId).eq(ExamRecord::getStatus, ExamStatus.IN_PROGRESS)
                .orderByDesc(ExamRecord::getStartedAt).last("LIMIT 1"));
        HomeDtos.ContinueItem practiceItem = practice == null ? null : new HomeDtos.ContinueItem("PRACTICE",
                practice.getId(), practiceModeLabel(practice.getMode()), practice.getAnsweredCount(), practice.getTotal());
        HomeDtos.ContinueItem examItem = null;
        if (exam != null) {
            // 空 JSON 数组表示该题尚未保存答案，非空才计入考试进度。
            long answered = examAnswerMapper.selectCount(Wrappers.<ExamAnswer>lambdaQuery()
                    .eq(ExamAnswer::getExamRecordId, exam.getId()).ne(ExamAnswer::getSelectedKeys, "[]"));
            examItem = new HomeDtos.ContinueItem("EXAM", exam.getId(), exam.getPaperTitle(), (int) answered, exam.getQuestionCount());
        }
        if (practice == null && exam == null) return null;
        if (practice == null) return examItem;
        if (exam == null) return practiceItem;
        return practice.getLastActiveAt().isAfter(exam.getStartedAt()) ? practiceItem : examItem;
    }

    private String practiceModeLabel(PracticeMode mode) {
        return switch (mode) {
            case SEQUENTIAL -> "顺序练习";
            case RANDOM -> "随机练习";
            case WRONG -> "错题练习";
            case COLLECT -> "收藏练习";
        };
    }
    private SysUser requireUser(Long id) {
        SysUser user = userMapper.selectById(id);
        if (user == null) throw BusinessException.notFound("用户不存在");
        return user;
    }

    private List<String> parseKeys(String value) {
        return json.stringList(value);
    }

    public static AuthDtos.UserView view(SysUser user) {
        return new AuthDtos.UserView(user.getId(), user.getUsername(), user.getNickname(), user.getEmail(),
                user.getPhone(), user.getAvatarUrl(), user.getRole(), user.getStatus(), user.getCreatedAt());
    }
}












