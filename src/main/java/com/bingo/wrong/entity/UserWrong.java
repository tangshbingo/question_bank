package com.bingo.wrong.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.OffsetDateTime;

/**
 * 用户错题实体，对应 user_wrong 表。
 * 答错会重置连续答对次数；连续答对两次后 mastered 自动变为 true。
 *
 * @author tangsh
 * @since 2026-12-24
 */
@Data
@TableName("user_wrong")
public class UserWrong {
    /**
     * 错题记录主键。
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 用户主键。
     */
    private Long userId;

    /**
     * 错题主键。
     */
    private Long questionId;

    /**
     * 累计答错次数。
     */
    private Integer wrongCount;

    /**
     * 当前连续答对次数，答错时归零。
     */
    private Integer consecutiveCorrect;

    /**
     * 是否已掌握。
     */
    private Boolean mastered;

    /**
     * 最近一次答错时间。
     */
    private OffsetDateTime lastWrongAt;

    /**
     * 最近一次作答该题的时间。
     */
    private OffsetDateTime lastAnsweredAt;

    /**
     * 首次进入错题集的时间。
     */
    private OffsetDateTime createdAt;

    /**
     * 最后更新时间。
     */
    private OffsetDateTime updatedAt;
}


