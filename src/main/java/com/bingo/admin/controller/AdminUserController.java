package com.bingo.admin.controller;

import com.bingo.common.api.ApiResponse;
import com.bingo.common.api.PageResponse;
import com.bingo.user.dto.AuthDtos;
import com.bingo.user.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

/**
 * 后台用户查询和账号启停接口。
 *
 * @author tangsh
 * @since 2026-12-24
 */
@Tag(name = "后台用户管理", description = "用户查询和账号启停")
@RestController
@RequestMapping("/api/v1/admin/users")
public class AdminUserController {
    private final UserService userService;

    public AdminUserController(UserService userService) {
        this.userService = userService;
    }

    @Operation(summary = "后台分页查询用户")
    @GetMapping
    public ApiResponse<PageResponse<AuthDtos.UserView>> list(@RequestParam(required = false) String keyword,
                                                             @RequestParam(defaultValue = "1") long page, @RequestParam(defaultValue = "20") long size) {
        return ApiResponse.ok(userService.adminUsers(keyword, page, size));
    }

    @Operation(summary = "启用或停用用户账号")
    @PatchMapping("/{id}/status")
    public ApiResponse<AuthDtos.UserView> status(@PathVariable Long id,
                                                 @Valid @RequestBody AuthDtos.UpdateUserStatusRequest request) {
        return ApiResponse.ok(userService.updateUserStatus(id, request));
    }
}





