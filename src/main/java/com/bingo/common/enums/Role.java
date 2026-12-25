package com.bingo.common.enums;

/**
 * 系统角色：普通用户和管理员。
 *
 * @author tangsh
 * @since 2026-12-24
 */
public enum Role {
    /**
     * 普通用户：可以练习、考试并维护个人学习数据。
     */
    USER,
    /**
     * 管理员：除普通用户能力外，还可维护题库、题目、试卷和用户状态。
     */
    ADMIN
}


