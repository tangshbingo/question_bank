package com.bingo.collect.controller;

import com.bingo.collect.dto.CollectDtos;
import com.bingo.collect.service.CollectionService;
import com.bingo.common.api.ApiResponse;
import com.bingo.common.api.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

/**
 * 收藏列表、收藏和取消收藏接口。
 *
 * @author tangsh
 * @since 2026-12-24
 */
@Tag(name = "收藏接口", description = "收藏题目、取消收藏和收藏列表")
@RestController
@RequestMapping("/api/v1/collections")
public class CollectionController {
    private final CollectionService collectionService;

    public CollectionController(CollectionService collectionService) {
        this.collectionService = collectionService;
    }

    @Operation(summary = "分页查询收藏题目")
    @GetMapping
    public ApiResponse<PageResponse<CollectDtos.CollectView>> list(@RequestParam(defaultValue = "1") long page,
                                                                   @RequestParam(defaultValue = "20") long size) {
        return ApiResponse.ok(collectionService.list(page, size));
    }

    @Operation(summary = "收藏题目，重复调用保持幂等")
    @PutMapping("/{questionId}")
    public ApiResponse<Void> collect(@PathVariable Long questionId) {
        collectionService.collect(questionId);
        return ApiResponse.ok();
    }

    @Operation(summary = "取消收藏题目")
    @DeleteMapping("/{questionId}")
    public ApiResponse<Void> remove(@PathVariable Long questionId) {
        collectionService.remove(questionId);
        return ApiResponse.ok();
    }
}






