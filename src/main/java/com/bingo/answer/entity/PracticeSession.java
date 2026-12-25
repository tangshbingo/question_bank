package com.bingo.answer.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.bingo.common.enums.PracticeMode;
import com.bingo.common.enums.PracticeStatus;
import lombok.Data;

import java.time.OffsetDateTime;

/**
 * 练习会话实体，对应 practice_session 表。
 * questionIds 在开练时固化题目顺序，使随机练习也能断点恢复。
 *
 * @author tangsh
 * @since 2026-12-24
 */
@Data
@TableName("practice_session")
public class PracticeSession {
    /**
     * 练习会话主键。
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 所属用户主键。
     */
    private Long userId;

    /**
     * 练习模式：顺序、随机、错题或收藏。
     */
    private PracticeMode mode;

    /**
     * 开始练习时选择的题库，可为空表示不限定题库。
     */
    private Long bankId;

    /**
     * 开始练习时选择的分类章节，可为空。
     */
    private Long categoryId;

    /**
     * 会话状态：进行中、已完成或已放弃。
     */
    private PracticeStatus status;

    /**
     * 本轮固定题目主键的有序 JSON 数组。
     */
    private String questionIds;

    /**
     * 当前待答题目的下标，从 0 开始。
     */
    private Integer currentIndex;

    /**
     * 本轮题目总数。
     */
    private Integer total;

    /**
     * 本轮已作答题数。
     */
    private Integer answeredCount;

    /**
     * 本轮答对题数。
     */
    private Integer correctCount;

    /**
     * 开始练习时间。
     */
    private OffsetDateTime startedAt;

    /**
     * 最近答题或进度更新时间，用于计算单题用时和继续学习。
     */
    private OffsetDateTime lastActiveAt;

    /**
     * 完成或提前结束时间。
     */
    private OffsetDateTime finishedAt;
}


