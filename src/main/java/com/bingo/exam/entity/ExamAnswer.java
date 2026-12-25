package com.bingo.exam.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * 考试答题明细实体，对应 exam_answer 表。
 * 开考时写入题目顺序和分值，同时保存用户答案及评分后的正确答案。
 *
 * @author tangsh
 * @since 2026-12-24
 */
@Data
@TableName("exam_answer")
public class ExamAnswer {
    /**
     * 考试答题明细主键。
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 所属考试记录主键。
     */
    private Long examRecordId;

    /**
     * 题目主键。
     */
    private Long questionId;

    /**
     * 题目在本次考试中的顺序，从 1 开始。
     */
    private Integer position;

    /**
     * 该题在本次考试中的满分快照。
     */
    private BigDecimal fullScore;

    /**
     * 用户当前选择的选项键 JSON 数组。
     */
    private String selectedKeys;

    /**
     * 评分后写入的正确选项键 JSON 数组。
     */
    private String correctKeys;

    /**
     * 评分后该题是否完全正确。
     */
    private Boolean isCorrect;

    /**
     * 评分后该题实际得分。
     */
    private BigDecimal earnedScore;

    /**
     * 用户最近一次保存该题答案的时间。
     */
    private OffsetDateTime answeredAt;
}


