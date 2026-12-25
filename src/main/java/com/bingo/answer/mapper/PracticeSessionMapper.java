package com.bingo.answer.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.bingo.answer.entity.PracticeSession;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 练习会话数据访问；提供提交答案时使用的行锁查询。
 *
 * @author tangsh
 * @since 2026-12-24
 */
public interface PracticeSessionMapper extends BaseMapper<PracticeSession> {
    /**
     * 锁定练习会话，保证逐题提交时进度和统计按单线程顺序更新。
     */
    @Select("SELECT * FROM practice_session WHERE id = #{id} FOR UPDATE")
    PracticeSession selectByIdForUpdate(@Param("id") Long id);
}





