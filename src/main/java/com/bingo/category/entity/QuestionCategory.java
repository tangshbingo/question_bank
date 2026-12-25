package com.bingo.category.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.OffsetDateTime;

/**
 * 分类章节实体，对应 question_category 表。
 * parentId 为空表示一级分类，非空节点表示其下的章节或子分类。
 *
 * @author tangsh
 * @since 2026-12-24
 */
@Data
@TableName("question_category")
public class QuestionCategory {
    /**
     * 分类章节主键。
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 所属题库主键。
     */
    private Long bankId;

    /**
     * 父节点主键；为空表示题库下的一级分类。
     */
    private Long parentId;

    /**
     * 分类或章节名称。
     */
    private String name;

    /**
     * 题库内可选的业务编码。
     */
    private String code;

    /**
     * 同级节点展示排序值。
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


