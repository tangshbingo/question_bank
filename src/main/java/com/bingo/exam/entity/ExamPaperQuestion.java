package com.bingo.exam.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 固定试卷题目关联实体，对应 exam_paper_question 表。
 * 保存每道题在试卷中的分值和顺序；随机卷不使用该表。
 *
 * @author tangsh
 * @since 2026-12-24
 */
@Data
@TableName("exam_paper_question")
public class ExamPaperQuestion {
    /**
     * 关联记录主键。
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 所属试卷主键。
     */
    private Long paperId;

    /**
     * 试卷题目主键。
     */
    private Long questionId;

    /**
     * 该题在本试卷中的满分。
     */
    private BigDecimal score;

    /**
     * 题目在试卷中的展示顺序。
     */
    private Integer sortOrder;
}


