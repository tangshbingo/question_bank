package com.bingo.bank.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.bingo.common.enums.ContentStatus;
import lombok.Data;

import java.time.OffsetDateTime;

/**
 * 题库实体，对应 question_bank 表。
 * 题库只有在 PUBLISHED 状态时才通过公开接口展示。
 *
 * @author tangsh
 * @since 2026-12-24
 */
@Data
@TableName("question_bank")
public class QuestionBank {
    /**
     * 题库主键。
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 题库名称。
     */
    private String name;

    /**
     * 题库简介。
     */
    private String description;

    /**
     * 题库封面地址。
     */
    private String coverUrl;

    /**
     * 生命周期状态：草稿、已发布或已归档。
     */
    private ContentStatus status;

    /**
     * 展示排序值，数值越小越靠前。
     */
    private Integer sortOrder;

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


