package com.bingo.common.enums;

/**
 * 试卷类型：固定题目试卷或随机抽题试卷。
 *
 * @author tangsh
 * @since 2026-12-24
 */
public enum ExamKind {
    /**
     * 固定试卷：题目、顺序和分值由管理员预先配置。
     */
    FIXED,
    /**
     * 随机试卷：开考时按照规则从题池中抽取题目并固化快照。
     */
    RANDOM
}


