package com.bingo.answer.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.OffsetDateTime;

/**
 * 练习答题记录实体，对应 user_answer 表。
 * 保存提交时的用户答案、正确答案快照和判定结果，供历史记录使用。
 *
 * @author tangsh
 * @since 2026-12-24
 */
@Data
@TableName("user_answer")
public class UserAnswer {
    /**
     * 答题记录主键。
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 答题用户主键。
     */
    private Long userId;

    /**
     * 被作答题目主键。
     */
    private Long questionId;

    /**
     * 所属练习会话主键；为空表示非会话式记录。
     */
    private Long sessionId;

    /**
     * 用户选择的选项键 JSON 数组。
     */
    private String selectedKeys;

    /**
     * 提交时题目的正确选项键 JSON 数组快照。
     */
    private String correctKeys;

    /**
     * 本次作答是否完全正确。
     */
    private Boolean isCorrect;

    /**
     * 服务端计算的作答用时秒数。
     */
    private Integer elapsedSeconds;

    /**
     * 提交作答时间。
     */
    private OffsetDateTime answeredAt;
}


