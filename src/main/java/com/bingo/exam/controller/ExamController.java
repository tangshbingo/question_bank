package com.bingo.exam.controller;

import com.bingo.common.api.ApiResponse;
import com.bingo.common.api.PageResponse;
import com.bingo.exam.dto.ExamDtos;
import com.bingo.exam.service.ExamService;
import com.bingo.user.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

/**
 * 公开试卷、开考、保存答案、交卷、成绩报告和考试历史接口。
 *
 * @author tangsh
 * @since 2026-12-24
 */
@Tag(name = "考试接口", description = "开考、保存答案、交卷、成绩报告和考试历史")
@RestController
@RequestMapping("/api/v1")
public class ExamController {
    private final ExamService examService;
    private final UserService userService;

    public ExamController(ExamService examService, UserService userService) {
        this.examService = examService;
        this.userService = userService;
    }

    @Operation(summary = "分页查询已发布试卷")
    @GetMapping("/exam-papers")
    public ApiResponse<PageResponse<ExamDtos.PaperSummary>> papers(@RequestParam(defaultValue = "1") long page,
                                                                   @RequestParam(defaultValue = "20") long size) {
        return ApiResponse.ok(examService.publicPapers(page, size));
    }

    @Operation(summary = "查询已发布试卷详情")
    @GetMapping("/exam-papers/{id}")
    public ApiResponse<ExamDtos.PaperSummary> paper(@PathVariable Long id) {
        return ApiResponse.ok(examService.publicPaper(id));
    }

    @Operation(summary = "开始或恢复一场考试")
    @PostMapping("/exam-papers/{id}/start")
    public ApiResponse<ExamDtos.ExamSessionView> start(@PathVariable Long id) {
        return ApiResponse.ok(examService.start(id));
    }

    @Operation(summary = "分页查询当前用户考试历史")
    @GetMapping("/exam-records")
    public ApiResponse<PageResponse<ExamDtos.ExamRecordSummary>> history(@RequestParam(defaultValue = "1") long page,
                                                                         @RequestParam(defaultValue = "20") long size) {
        return ApiResponse.ok(userService.examHistory(page, size));
    }

    @Operation(summary = "获取考试会话和已保存答案")
    @GetMapping("/exam-records/{id}/session")
    public ApiResponse<ExamDtos.ExamSessionView> session(@PathVariable Long id) {
        return ApiResponse.ok(examService.getSession(id));
    }

    @Operation(summary = "保存单题答案")
    @PutMapping("/exam-records/{id}/answers")
    public ApiResponse<ExamDtos.ExamSessionView> save(@PathVariable Long id,
                                                      @Valid @RequestBody ExamDtos.SaveAnswerRequest request) {
        return ApiResponse.ok(examService.saveAnswer(id, request));
    }

    @Operation(summary = "提交试卷并返回成绩报告")
    @PostMapping("/exam-records/{id}/submit")
    public ApiResponse<ExamDtos.ExamReport> submit(@PathVariable Long id) {
        return ApiResponse.ok(examService.submit(id));
    }

    @Operation(summary = "获取已评分考试报告")
    @GetMapping("/exam-records/{id}/report")
    public ApiResponse<ExamDtos.ExamReport> report(@PathVariable Long id) {
        return ApiResponse.ok(examService.getReport(id));
    }
}





