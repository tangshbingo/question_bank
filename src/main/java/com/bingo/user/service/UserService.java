package com.bingo.user.service;

import com.bingo.answer.dto.PracticeDtos;
import com.bingo.common.api.PageResponse;
import com.bingo.exam.dto.ExamDtos;
import com.bingo.study.dto.HomeDtos;
import com.bingo.user.dto.AuthDtos;
import com.bingo.user.entity.SysUser;
import org.springframework.web.multipart.MultipartFile;

/**
 * 用户中心业务接口。
 *
 * @author tangsh
 * @since 2026-12-24
 */
public interface UserService {
    AuthDtos.UserView me();

    AuthDtos.UserView updateProfile(AuthDtos.UpdateProfileRequest request);

    AuthDtos.UserView updateAvatar(MultipartFile file);

    void changePassword(AuthDtos.ChangePasswordRequest request);

    PageResponse<AuthDtos.UserView> adminUsers(String keyword, long page, long size);

    AuthDtos.UserView updateUserStatus(Long id, AuthDtos.UpdateUserStatusRequest request);

    HomeDtos.HomeResponse home();

    HomeDtos.StudySummary studySummary();

    PageResponse<PracticeDtos.AnswerHistoryItem> answerHistory(long page, long size);

    PageResponse<ExamDtos.ExamRecordSummary> examHistory(long page, long size);

    /** 用户实体到对外视图的统一转换。 */
    static AuthDtos.UserView view(SysUser user) {
        return new AuthDtos.UserView(user.getId(), user.getUsername(), user.getNickname(), user.getEmail(),
                user.getPhone(), user.getAvatarUrl(), user.getRole(), user.getStatus(), user.getCreatedAt());
    }
}

