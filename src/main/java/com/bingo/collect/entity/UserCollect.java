package com.bingo.collect.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.OffsetDateTime;

/**
 * 用户收藏实体，对应 user_collect 表。
 * 同一用户和题目由数据库唯一约束保证只存在一条记录。
 *
 * @author tangsh
 * @since 2026-12-24
 */
@Data
@TableName("user_collect")
public class UserCollect {
    /**
     * 收藏记录主键。
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 收藏用户主键。
     */
    private Long userId;

    /**
     * 被收藏题目主键。
     */
    private Long questionId;

    /**
     * 收藏时间。
     */
    private OffsetDateTime createdAt;
}


