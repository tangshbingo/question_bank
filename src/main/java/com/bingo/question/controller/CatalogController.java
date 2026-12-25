package com.bingo.question.controller;

import com.bingo.common.api.ApiResponse;
import com.bingo.common.api.PageResponse;
import com.bingo.common.enums.QuestionType;
import com.bingo.question.dto.ContentDtos.BankView;
import com.bingo.question.dto.ContentDtos.CategoryView;
import com.bingo.question.dto.ContentDtos.QuestionPublicView;
import com.bingo.question.service.ContentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 公开题库、分类树、题目搜索和题目详情接口。
 *
 * @author tangsh
 * @since 2026-12-24
 */
@Tag(name = "公开题库接口", description = "游客可读的题库、分类章节和题目目录")
@RestController
@RequestMapping("/api/v1")
public class CatalogController {
    private final ContentService contentService;

    public CatalogController(ContentService contentService) {
        this.contentService = contentService;
    }

    @Operation(summary = "分页查询已发布题库")
    @GetMapping("/banks")
    public ApiResponse<PageResponse<BankView>> banks(@RequestParam(required = false) String keyword,
                                                     @RequestParam(defaultValue = "1") long page, @RequestParam(defaultValue = "20") long size) {
        return ApiResponse.ok(contentService.publicBanks(keyword, page, size));
    }

    @Operation(summary = "查询已发布题库详情")
    @GetMapping("/banks/{id}")
    public ApiResponse<BankView> bank(@PathVariable Long id) {
        return ApiResponse.ok(contentService.publicBank(id));
    }

    @Operation(summary = "查询题库分类章节树")
    @GetMapping("/categories")
    public ApiResponse<List<CategoryView>> categories(@RequestParam Long bankId) {
        return ApiResponse.ok(contentService.publicCategories(bankId));
    }

    @Operation(summary = "分页搜索已发布题目")
    @GetMapping("/questions")
    public ApiResponse<PageResponse<QuestionPublicView>> questions(@RequestParam(required = false) Long bankId,
                                                                   @RequestParam(required = false) Long categoryId, @RequestParam(required = false) QuestionType type,
                                                                   @RequestParam(required = false) Integer difficulty, @RequestParam(required = false) String keyword,
                                                                   @RequestParam(defaultValue = "1") long page, @RequestParam(defaultValue = "20") long size) {
        return ApiResponse.ok(contentService.publicQuestions(bankId, categoryId, type, difficulty, keyword, page, size));
    }

    @Operation(summary = "查询已发布题目详情，不返回答案和解析")
    @GetMapping("/questions/{id}")
    public ApiResponse<QuestionPublicView> question(@PathVariable Long id) {
        return ApiResponse.ok(contentService.publicQuestion(id));
    }
}





