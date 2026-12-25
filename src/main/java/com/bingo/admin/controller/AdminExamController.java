package com.bingo.admin.controller;

import com.bingo.common.api.ApiResponse;
import com.bingo.common.api.PageResponse;
import com.bingo.exam.dto.ExamDtos;
import com.bingo.exam.service.ExamService;
import com.bingo.question.dto.ContentDtos;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

/**
 * 后台试卷创建、随机规则配置、发布和归档接口。
 *
 * @author tangsh
 * @since 2026-12-24
 */
@Tag(name = "后台试卷管理", description = "固定试卷和随机试卷的后台配置")
@RestController
@RequestMapping("/api/v1/admin/exam-papers")
public class AdminExamController {
    private final ExamService examService;

    public AdminExamController(ExamService examService) {
        this.examService = examService;
    }

    @Operation(summary = "后台分页查询试卷")
    @GetMapping
    public ApiResponse<PageResponse<ExamDtos.PaperSummary>> list(@RequestParam(defaultValue = "1") long page,
                                                                 @RequestParam(defaultValue = "20") long size) {
        return ApiResponse.ok(examService.adminPapers(page, size));
    }

    @Operation(summary = "查询试卷配置详情")
    @GetMapping("/{id}")
    public ApiResponse<ExamDtos.PaperAdminView> get(@PathVariable Long id) {
        return ApiResponse.ok(examService.adminPaper(id));
    }

    @Operation(summary = "创建固定或随机试卷草稿")
    @PostMapping
    public ApiResponse<ExamDtos.PaperAdminView> create(@Valid @RequestBody ExamDtos.PaperRequest request) {
        return ApiResponse.ok(examService.createPaper(request));
    }

    @Operation(summary = "修改草稿试卷")
    @PutMapping("/{id}")
    public ApiResponse<ExamDtos.PaperAdminView> update(@PathVariable Long id,
                                                       @Valid @RequestBody ExamDtos.PaperRequest request) {
        return ApiResponse.ok(examService.updatePaper(id, request));
    }

    @Operation(summary = "发布或归档试卷")
    @PatchMapping("/{id}/status")
    public ApiResponse<ExamDtos.PaperSummary> status(@PathVariable Long id,
                                                     @Valid @RequestBody ContentDtos.StatusRequest request) {
        return ApiResponse.ok(examService.updatePaperStatus(id, request.status()));
    }

    @Operation(summary = "删除草稿试卷")
    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        examService.deletePaper(id);
        return ApiResponse.ok();
    }
}





