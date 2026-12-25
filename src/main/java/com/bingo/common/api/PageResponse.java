package com.bingo.common.api;

import com.baomidou.mybatisplus.core.metadata.IPage;

import java.util.List;

/**
 * 统一分页响应，隔离 MyBatis-Plus 分页对象与外部 API 契约。
 *
 * @author tangsh
 * @since 2026-12-24
 */
public record PageResponse<T>(List<T> records, long total, long page, long size, long pages) {
    public static <T> PageResponse<T> of(IPage<T> source) {
        return new PageResponse<>(source.getRecords(), source.getTotal(), source.getCurrent(), source.getSize(), source.getPages());
    }

    public static <T> PageResponse<T> of(List<T> records, long total, long page, long size) {
        long pages = size == 0 ? 0 : (total + size - 1) / size;
        return new PageResponse<>(records, total, page, size, pages);
    }
}




