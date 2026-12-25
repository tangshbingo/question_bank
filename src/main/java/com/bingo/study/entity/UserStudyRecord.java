package com.bingo.study.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.OffsetDateTime;

/**
 * 用户学习统计实体，对应 user_study_record 表。
 * 数据按用户、学习自然日和题库聚合，由 PostgreSQL upsert 原子累加。
 *
 * @author tangsh
 * @since 2026-12-24
 */
@Data
@TableName("user_study_record")
public class UserStudyRecord {
    /**
     * 统计记录主键。
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 用户主键。
     */
    private Long userId;

    /**
     * 学习自然日，按 app.study.zone 时区计算。
     */
    private LocalDate studyDate;

    /**
     * 题库主键；0 表示跨题库汇总的考试用时。
     */
    private Long bankId;

    /**
     * 当日累计作答题数。
     */
    private Integer answerCount;

    /**
     * 当日累计答对题数。
     */
    private Integer correctCount;

    /**
     * 当日累计学习用时秒数。
     */
    private Integer durationSeconds;

    /**
     * 统计记录创建时间。
     */
    private OffsetDateTime createdAt;

    /**
     * 统计记录最后更新时间。
     */
    private OffsetDateTime updatedAt;
}


