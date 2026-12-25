package com.bingo.admin.controller;

import com.bingo.common.api.ApiResponse;
import com.bingo.common.api.PageResponse;
import com.bingo.common.enums.ContentStatus;
import com.bingo.common.enums.QuestionType;
import com.bingo.question.dto.ContentDtos.*;
import com.bingo.question.service.ContentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 后台题库、分类章节和题目维护接口，统一位于 /api/v1/admin 下。
 *
 * @author tangsh
 * @since 2026-12-24
 */
@Tag(name = "后台内容管理", description = "题库、分类章节和题目的后台维护")
@RestController
@RequestMapping("/api/v1/admin")
public class AdminContentController {
    private final ContentService contentService;

    public AdminContentController(ContentService contentService) {
        this.contentService = contentService;
    }

    @Operation(summary = "后台分页查询题库")
    @GetMapping("/banks")
    public ApiResponse<PageResponse<BankView>> banks(@RequestParam(defaultValue = "1") long page,
                                                     @RequestParam(defaultValue = "20") long size) {
        return ApiResponse.ok(contentService.adminBanks(page, size));
    }

    @Operation(summary = "创建题库草稿")
    @PostMapping("/banks")
    public ApiResponse<BankView> createBank(@Valid @RequestBody BankRequest request) {
        return ApiResponse.ok(contentService.createBank(request));
    }

    @Operation(summary = "修改题库信息")
    @PutMapping("/banks/{id}")
    public ApiResponse<BankView> updateBank(@PathVariable Long id, @Valid @RequestBody BankRequest request) {
        return ApiResponse.ok(contentService.updateBank(id, request));
    }

    @Operation(summary = "修改题库发布状态")
    @PatchMapping("/banks/{id}/status")
    public ApiResponse<BankView> bankStatus(@PathVariable Long id, @Valid @RequestBody StatusRequest request) {
        return ApiResponse.ok(contentService.updateBankStatus(id, request.status()));
    }

    @Operation(summary = "删除草稿题库")
    @DeleteMapping("/banks/{id}")
    public ApiResponse<Void> deleteBank(@PathVariable Long id) {
        contentService.deleteBank(id);
        return ApiResponse.ok();
    }

    @Operation(summary = "后台查询题库分类章节树")
    @GetMapping("/categories")
    public ApiResponse<List<CategoryView>> categories(@RequestParam Long bankId) {
        return ApiResponse.ok(contentService.adminCategories(bankId));
    }

    @Operation(summary = "创建分类或章节")
    @PostMapping("/categories")
    public ApiResponse<CategoryView> createCategory(@Valid @RequestBody CategoryRequest request) {
        return ApiResponse.ok(contentService.createCategory(request));
    }

    @Operation(summary = "修改分类或章节")
    @PutMapping("/categories/{id}")
    public ApiResponse<CategoryView> updateCategory(@PathVariable Long id, @Valid @RequestBody CategoryRequest request) {
        return ApiResponse.ok(contentService.updateCategory(id, request));
    }

    @Operation(summary = "删除空分类或章节")
    @DeleteMapping("/categories/{id}")
    public ApiResponse<Void> deleteCategory(@PathVariable Long id) {
        contentService.deleteCategory(id);
        return ApiResponse.ok();
    }

    @Operation(summary = "后台分页查询题目")
    @GetMapping("/questions")
    public ApiResponse<PageResponse<QuestionAdminView>> questions(@RequestParam(required = false) Long bankId,
                                                                  @RequestParam(required = false) Long categoryId, @RequestParam(required = false) QuestionType type,
                                                                  @RequestParam(required = false) ContentStatus status, @RequestParam(required = false) String keyword,
                                                                  @RequestParam(defaultValue = "1") long page, @RequestParam(defaultValue = "20") long size) {
        return ApiResponse.ok(contentService.adminQuestions(bankId, categoryId, type, status, keyword, page, size));
    }

    @Operation(summary = "查询题目完整内容和正确选项")
    @GetMapping("/questions/{id}")
    public ApiResponse<QuestionAdminView> question(@PathVariable Long id) {
        return ApiResponse.ok(contentService.adminQuestion(id));
    }

    @Operation(summary = "创建题目草稿")
    @PostMapping("/questions")
    public ApiResponse<QuestionAdminView> createQuestion(@Valid @RequestBody QuestionRequest request) {
        return ApiResponse.ok(contentService.createQuestion(request));
    }

    @Operation(summary = "修改草稿题目")
    @PutMapping("/questions/{id}")
    public ApiResponse<QuestionAdminView> updateQuestion(@PathVariable Long id, @Valid @RequestBody QuestionRequest request) {
        return ApiResponse.ok(contentService.updateQuestion(id, request));
    }

    @Operation(summary = "复制题目为新的草稿")
    @PostMapping("/questions/{id}/clone")
    public ApiResponse<QuestionAdminView> cloneQuestion(@PathVariable Long id) {
        return ApiResponse.ok(contentService.cloneQuestion(id));
    }

    @Operation(summary = "发布或归档题目")
    @PatchMapping("/questions/{id}/status")
    public ApiResponse<QuestionAdminView> questionStatus(@PathVariable Long id, @Valid @RequestBody StatusRequest request) {
        return ApiResponse.ok(contentService.updateQuestionStatus(id, request.status()));
    }

    @Operation(summary = "删除草稿题目")
    @DeleteMapping("/questions/{id}")
    public ApiResponse<Void> deleteQuestion(@PathVariable Long id) {
        contentService.deleteQuestion(id);
        return ApiResponse.ok();
    }
}





