package com.bingo.wrong.controller;

import com.bingo.common.api.ApiResponse;
import com.bingo.common.api.PageResponse;
import com.bingo.wrong.dto.WrongDtos;
import com.bingo.wrong.service.WrongService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

/**
 * 错题列表、掌握状态切换和删除接口。
 *
 * @author tangsh
 * @since 2026-12-24
 */
@Tag(name = "错题接口", description = "错题列表、掌握状态和错题删除")
@RestController
@RequestMapping("/api/v1/wrong-questions")
public class WrongController {
    private final WrongService wrongService;

    public WrongController(WrongService wrongService) {
        this.wrongService = wrongService;
    }

    @Operation(summary = "分页查询错题")
    @GetMapping
    public ApiResponse<PageResponse<WrongDtos.WrongView>> list(@RequestParam(required = false) Boolean mastered,
                                                               @RequestParam(defaultValue = "1") long page, @RequestParam(defaultValue = "20") long size) {
        return ApiResponse.ok(wrongService.list(mastered, page, size));
    }

    @Operation(summary = "设置错题掌握状态")
    @PatchMapping("/{id}/mastery")
    public ApiResponse<WrongDtos.WrongView> mastery(@PathVariable Long id,
                                                    @Valid @RequestBody WrongDtos.MasteryRequest request) {
        return ApiResponse.ok(wrongService.setMastered(id, request.mastered()));
    }

    @Operation(summary = "删除错题记录")
    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        wrongService.delete(id);
        return ApiResponse.ok();
    }
}






