package com.bingo.user.controller;

import com.bingo.answer.dto.PracticeDtos;
import com.bingo.common.api.ApiResponse;
import com.bingo.common.api.PageResponse;
import com.bingo.study.dto.HomeDtos;
import com.bingo.user.dto.AuthDtos;
import com.bingo.user.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/**
 * 首页、个人资料、头像、密码、学习统计和答题历史接口。
 *
 * @author tangsh
 * @since 2026-12-24
 */
@Tag(name = "个人中心接口", description = "首页、资料、头像、学习统计和答题历史")
@RestController
@RequestMapping("/api/v1")
public class UserController {
    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @Operation(summary = "获取首页学习概览和继续学习入口")
    @GetMapping("/home")
    public ApiResponse<HomeDtos.HomeResponse> home() {
        return ApiResponse.ok(userService.home());
    }

    @Operation(summary = "获取当前用户资料")
    @GetMapping("/users/me")
    public ApiResponse<AuthDtos.UserView> me() {
        return ApiResponse.ok(userService.me());
    }

    @Operation(summary = "修改当前用户资料，包括选填昵称")
    @PutMapping("/users/me")
    public ApiResponse<AuthDtos.UserView> update(@Valid @RequestBody AuthDtos.UpdateProfileRequest request) {
        return ApiResponse.ok(userService.updateProfile(request));
    }

    @Operation(summary = "上传并更新当前用户头像")
    @PostMapping(value = "/users/me/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<AuthDtos.UserView> uploadAvatar(@RequestPart("file") MultipartFile file) {
        return ApiResponse.ok(userService.updateAvatar(file));
    }

    @Operation(summary = "修改当前用户密码")
    @PutMapping("/users/me/password")
    public ApiResponse<Void> changePassword(@Valid @RequestBody AuthDtos.ChangePasswordRequest request) {
        userService.changePassword(request);
        return ApiResponse.ok();
    }

    @Operation(summary = "获取学习统计")
    @GetMapping("/study/summary")
    public ApiResponse<HomeDtos.StudySummary> summary() {
        return ApiResponse.ok(userService.studySummary());
    }

    @Operation(summary = "分页查询练习答题历史")
    @GetMapping("/answers/history")
    public ApiResponse<PageResponse<PracticeDtos.AnswerHistoryItem>> answerHistory(
            @RequestParam(defaultValue = "1") long page, @RequestParam(defaultValue = "20") long size) {
        return ApiResponse.ok(userService.answerHistory(page, size));
    }
}
