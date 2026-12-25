package com.bingo.answer.controller;

import com.bingo.answer.dto.PracticeDtos;
import com.bingo.answer.service.PracticeService;
import com.bingo.common.api.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

/**
 * 顺序、随机、错题和收藏练习接口。
 *
 * @author tangsh
 * @since 2026-12-24
 */
@Tag(name = "练习接口", description = "顺序、随机、错题和收藏练习会话")
@RestController
@RequestMapping("/api/v1/practice/sessions")
public class PracticeController {
    private final PracticeService practiceService;

    public PracticeController(PracticeService practiceService) {
        this.practiceService = practiceService;
    }

    @Operation(summary = "创建练习会话并固化题目顺序")
    @PostMapping
    public ApiResponse<PracticeDtos.SessionView> start(@Valid @RequestBody PracticeDtos.StartRequest request) {
        return ApiResponse.ok(practiceService.start(request));
    }

    @Operation(summary = "获取练习会话与当前题目")
    @GetMapping("/{id}")
    public ApiResponse<PracticeDtos.SessionView> get(@PathVariable Long id) {
        return ApiResponse.ok(practiceService.get(id));
    }

    @Operation(summary = "提交当前题目并获取即时反馈")
    @PostMapping("/{id}/answers")
    public ApiResponse<PracticeDtos.Feedback> submit(@PathVariable Long id,
                                                     @Valid @RequestBody PracticeDtos.SubmitRequest request) {
        return ApiResponse.ok(practiceService.submit(id, request));
    }

    @Operation(summary = "提前结束练习")
    @PostMapping("/{id}/finish")
    public ApiResponse<PracticeDtos.SessionView> finish(@PathVariable Long id) {
        return ApiResponse.ok(practiceService.finish(id));
    }
}





