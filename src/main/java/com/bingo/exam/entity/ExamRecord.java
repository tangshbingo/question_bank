package com.bingo.exam.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import com.bingo.common.enums.ExamKind;
import com.bingo.common.enums.ExamStatus;
import lombok.Data;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * 考试记录实体，对应 exam_record 表。
 * 保存开考时间、服务端截止时间、状态和最终成绩；version 用于乐观锁防并发覆盖。
 *
 * @author tangsh
 * @since 2026-12-24
 */
@Data
@TableName("exam_record")
public class ExamRecord {
    /**
     * 考试记录主键。
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 参加考试的用户主键。
     */
    private Long userId;

    /**
     * 使用的试卷定义主键。
     */
    private Long paperId;

    /**
     * 开考时的试卷标题快照。
     */
    private String paperTitle;

    /**
     * 本次考试的组卷类型快照。
     */
    private ExamKind kind;

    /**
     * 考试状态：进行中或已评分。
     */
    private ExamStatus status;

    /**
     * 实际开考时间。
     */
    private OffsetDateTime startedAt;

    /**
     * 服务端计算的交卷截止时间。
     */
    private OffsetDateTime deadlineAt;

    /**
     * 主动或自动交卷时间。
     */
    private OffsetDateTime submittedAt;

    /**
     * 最终记录的考试用时秒数。
     */
    private Integer durationSeconds;

    /**
     * 本次考试总分快照。
     */
    private BigDecimal totalScore;

    /**
     * 评分后实际得分。
     */
    private BigDecimal earnedScore;

    /**
     * 本次考试及格分快照。
     */
    private BigDecimal passScore;

    /**
     * 是否及格；未评分时为空。
     */
    private Boolean passed;

    /**
     * 答对题目数量。
     */
    private Integer correctCount;

    /**
     * 本次考试题目总数。
     */
    private Integer questionCount;

    /**
     * 记录创建时间。
     */
    private OffsetDateTime createdAt;

    /**
     * 最后更新时间。
     */
    private OffsetDateTime updatedAt;

    /**
     * 乐观锁版本号，防止并发交卷更新互相覆盖。
     */
    @Version
    private Integer version;
}


