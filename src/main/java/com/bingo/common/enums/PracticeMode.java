package com.bingo.common.enums;

/**
 * 练习模式：顺序、随机、错题和收藏。
 *
 * @author tangsh
 * @since 2026-12-24
 */
public enum PracticeMode {
    /**
     * 顺序练习：按题目主键顺序作答。
     */
    SEQUENTIAL,
    /**
     * 随机练习：开练时从筛选范围随机抽题并固定顺序。
     */
    RANDOM,
    /**
     * 错题练习：只练习当前用户尚未掌握的错题。
     */
    WRONG,
    /**
     * 收藏练习：只练习当前用户收藏的已发布题目。
     */
    COLLECT
}


