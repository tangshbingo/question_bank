package com.bingo.common.enums;

/**
 * 练习会话状态：进行中、已完成或已放弃。
 *
 * @author tangsh
 * @since 2026-12-24
 */
public enum PracticeStatus {
    /**
     * 进行中：可以继续答题或从首页恢复。
     */
    ACTIVE,
    /**
     * 已完成：全部题目已提交或用户主动结束。
     */
    COMPLETED,
    /**
     * 已放弃：会话被终止且不再作为继续学习入口。
     */
    ABANDONED
}


