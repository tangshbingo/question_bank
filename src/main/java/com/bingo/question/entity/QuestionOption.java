package com.bingo.question.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 题目选项实体，对应 question_option 表。
 * optionKey 是判分使用的稳定键，不能随展示顺序变化。
 *
 * @author tangsh
 * @since 2026-12-24
 */
@Data
@TableName("question_option")
public class QuestionOption {
    /**
     * 选项主键。
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 所属题目主键。
     */
    private Long questionId;

    /**
     * 稳定选项键，例如 A、B、C、TRUE、FALSE。
     */
    private String optionKey;

    /**
     * 选项展示内容。
     */
    private String content;

    /**
     * 是否为正确选项；仅后台接口和判分逻辑使用。
     */
    @TableField("is_correct")
    private Boolean correct;

    /**
     * 选项展示顺序。
     */
    private Integer sortOrder;
}


