package com.bingo.common.enums;

/**
 * 考试记录状态：进行中或已评分。
 *
 * @author tangsh
 * @since 2026-12-24
 */
public enum ExamStatus {
    /**
     * 进行中：允许保存答案，尚未生成最终成绩。
     */
    IN_PROGRESS,
    /**
     * 已评分：已主动交卷或超时自动交卷，成绩不可再修改。
     */
    GRADED
}


