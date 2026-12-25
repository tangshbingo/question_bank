package com.bingo.common.enums;

/**
 * 支持的题型：单选、多选和判断。
 *
 * @author tangsh
 * @since 2026-12-24
 */
public enum QuestionType {
    /**
     * 单选题：必须且只能选择一个正确选项。
     */
    SINGLE,
    /**
     * 多选题：必须完全匹配所有正确选项，不计算部分分。
     */
    MULTIPLE,
    /**
     * 判断题：选项固定为 TRUE 和 FALSE。
     */
    JUDGE
}


