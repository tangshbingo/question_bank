package com.bingo.exam.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.bingo.exam.entity.ExamRecord;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 考试记录数据访问；提供交卷和超时结算使用的行锁查询。
 *
 * @author tangsh
 * @since 2026-12-24
 */
public interface ExamRecordMapper extends BaseMapper<ExamRecord> {
    /**
     * 锁定考试记录，供保存答案、主动交卷和超时结算统一串行化。
     */
    @Select("SELECT * FROM exam_record WHERE id = #{id} FOR UPDATE")
    ExamRecord selectByIdForUpdate(@Param("id") Long id);
}





