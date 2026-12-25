package com.bingo.common.enums;

/**
 * 题库、题目和试卷的通用生命周期状态。
 *
 * @author tangsh
 * @since 2026-12-24
 */
public enum ContentStatus {
    /**
     * 草稿：仅后台可见，可继续编辑。
     */
    DRAFT,
    /**
     * 已发布：公开接口可见，题目内容不可直接修改。
     */
    PUBLISHED,
    /**
     * 已归档：从公开列表下架，但历史数据仍可追溯。
     */
    ARCHIVED
}


