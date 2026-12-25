package com.bingo.wrong.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.bingo.wrong.entity.UserWrong;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

/**
 * 错题数据访问；使用 PostgreSQL upsert 保证并发答题时计数正确。
 *
 * @author tangsh
 * @since 2026-12-24
 */
public interface UserWrongMapper extends BaseMapper<UserWrong> {
    /**
     * 答错时原子 upsert：不存在则创建，存在则错误次数加一、连续答对清零并取消掌握。
     */
    @Insert("""
            INSERT INTO user_wrong (user_id, question_id, wrong_count, consecutive_correct, mastered, last_wrong_at, last_answered_at)
            VALUES (#{userId}, #{questionId}, 1, 0, FALSE, now(), now())
            ON CONFLICT (user_id, question_id) DO UPDATE SET
              wrong_count = user_wrong.wrong_count + 1,
              consecutive_correct = 0,
              mastered = FALSE,
              last_wrong_at = now(),
              last_answered_at = now(),
              updated_at = now()
            """)
    int recordWrong(@Param("userId") Long userId, @Param("questionId") Long questionId);

    /**
     * 答对只更新已经存在的错题；连续答对达到两次时自动标记为已掌握。
     */
    @Update("""
            UPDATE user_wrong
            SET consecutive_correct = consecutive_correct + 1,
                mastered = (consecutive_correct + 1 >= 2),
                last_answered_at = now(),
                updated_at = now()
            WHERE user_id = #{userId} AND question_id = #{questionId}
            """)
    int recordCorrect(@Param("userId") Long userId, @Param("questionId") Long questionId);
}






