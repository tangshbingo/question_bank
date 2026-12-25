package com.bingo.study.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.bingo.study.entity.UserStudyRecord;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;

/**
 * 学习记录数据访问；upsert 原子累加答题数、正确数和用时。
 *
 * @author tangsh
 * @since 2026-12-24
 */
public interface UserStudyRecordMapper extends BaseMapper<UserStudyRecord> {
    /**
     * 利用唯一键执行原子 upsert，避免并发答题时先查后改造成统计丢失。
     */
    @Insert("""
            INSERT INTO user_study_record
              (user_id, study_date, bank_id, answer_count, correct_count, duration_seconds)
            VALUES (#{userId}, #{studyDate}, #{bankId}, #{answerCount}, #{correctCount}, #{durationSeconds})
            ON CONFLICT (user_id, study_date, bank_id) DO UPDATE SET
              answer_count = user_study_record.answer_count + EXCLUDED.answer_count,
              correct_count = user_study_record.correct_count + EXCLUDED.correct_count,
              duration_seconds = user_study_record.duration_seconds + EXCLUDED.duration_seconds,
              updated_at = now()
            """)
    int upsert(@Param("userId") Long userId, @Param("studyDate") LocalDate studyDate,
               @Param("bankId") Long bankId, @Param("answerCount") int answerCount,
               @Param("correctCount") int correctCount, @Param("durationSeconds") int durationSeconds);
}





