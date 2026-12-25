package com.bingo.collect.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.bingo.collect.entity.UserCollect;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;

/**
 * 用户收藏数据访问。
 *
 * @author tangsh
 * @since 2026-12-24
 */
public interface UserCollectMapper extends BaseMapper<UserCollect> {
    /**
     * 幂等收藏：利用 user_id + question_id 唯一约束执行 ON CONFLICT DO NOTHING。
     * 该写法不会让 PostgreSQL 事务进入 aborted 状态，适合在 @Transactional 中并发调用。
     */
    @Insert("""
            INSERT INTO user_collect (user_id, question_id, created_at)
            VALUES (#{userId}, #{questionId}, now())
            ON CONFLICT (user_id, question_id) DO NOTHING
            """)
    int insertIgnore(@Param("userId") Long userId, @Param("questionId") Long questionId);
}
