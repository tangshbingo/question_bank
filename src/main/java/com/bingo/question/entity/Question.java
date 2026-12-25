package com.bingo.question.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.bingo.common.enums.ContentStatus;
import com.bingo.common.enums.QuestionType;
import lombok.Data;

import java.time.OffsetDateTime;

/**
 * 题目主体实体，对应 question 表。
 * 选项和正确标记保存在 QuestionOption 中，发布后的题目内容保持不可变。
 *
 * @author tangsh
 * @since 2026-12-24
 */
@Data
@TableName("question")
public class Question {
    /**
     * 题目主键。
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 所属题库主键。
     */
    private Long bankId;

    /**
     * 所属分类或章节主键。
     */
    private Long categoryId;

    /**
     * 题型：单选、多选或判断。
     */
    private QuestionType type;

    /**
     * 题干正文。
     */
    private String stem;

    /**
     * 答案解析，提交后返回给用户。
     */
    private String analysis;

    /**
     * 难度等级：1 最简单，5 最难。
     */
    private Integer difficulty;

    /**
     * 生命周期状态：草稿、已发布或已归档。
     */
    private ContentStatus status;

    /**
     * 创建该题目的管理员用户主键。
     */
    private Long createdBy;

    /**
     * 创建时间。
     */
    private OffsetDateTime createdAt;

    /**
     * 最后更新时间。
     */
    private OffsetDateTime updatedAt;

    /**
     * 逻辑删除标记。
     */
    @TableLogic
    private Boolean deleted;
}


