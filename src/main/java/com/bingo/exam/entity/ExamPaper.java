package com.bingo.exam.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.bingo.common.enums.ContentStatus;
import com.bingo.common.enums.ExamKind;
import lombok.Data;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * 试卷定义实体，对应 exam_paper 表。
 * FIXED 试卷的题目在 exam_paper_question 中维护；RANDOM 试卷在 randomRule 中保存抽题规则。
 *
 * @author tangsh
 * @since 2026-12-24
 */
@Data
@TableName("exam_paper")
public class ExamPaper {
    /**
     * 试卷主键。
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 试卷标题。
     */
    private String title;

    /**
     * 试卷说明。
     */
    private String description;

    /**
     * 组卷类型：固定卷或随机卷。
     */
    private ExamKind kind;

    /**
     * 随机抽题限定题库；固定卷也可用于标识题目来源。
     */
    private Long bankId;

    /**
     * 随机卷规则 JSON：题型数量、可选难度和每题分值。
     */
    private String randomRule;

    /**
     * 考试时长，单位分钟。
     */
    private Integer durationMinutes;

    /**
     * 试卷总分。
     */
    private BigDecimal totalScore;

    /**
     * 及格分。
     */
    private BigDecimal passScore;

    /**
     * 试卷题目数量。
     */
    private Integer questionCount;

    /**
     * 生命周期状态：草稿、已发布或已归档。
     */
    private ContentStatus status;

    /**
     * 创建试卷的管理员用户主键。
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


