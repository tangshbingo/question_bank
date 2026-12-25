package com.bingo.study.service;

import com.bingo.config.AppProperties;
import com.bingo.study.entity.UserStudyRecord;
import com.bingo.study.mapper.UserStudyRecordMapper;
import com.bingo.study.service.impl.StudyServiceImpl;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * StudyServiceTest 测试类。
 *
 * @author tangsh
 * @since 2026-12-24
 */
class StudyServiceTest {
    @Test
    void summaryAggregatesAccuracyAndConsecutiveDays() {
        UserStudyRecordMapper mapper = mock(UserStudyRecordMapper.class);
        StudyService service = new StudyServiceImpl(mapper, new AppProperties(
                new AppProperties.Jwt("unused", 30, 7),
                new AppProperties.Bootstrap(false, "admin", ""),
                new AppProperties.Study("Asia/Shanghai"), null, null));
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Shanghai"));
        when(mapper.selectList(any())).thenReturn(List.of(
                record(today, 2, 2, 30),
                record(today.minusDays(1), 2, 1, 20),
                record(today.minusDays(3), 1, 0, 10)));

        var summary = service.summary(1L);

        assertThat(summary.today().answered()).isEqualTo(2);
        assertThat(summary.today().accuracy()).isEqualTo(100.0);
        assertThat(summary.totals().answered()).isEqualTo(5);
        assertThat(summary.totals().accuracy()).isEqualTo(60.0);
        assertThat(summary.streakDays()).isEqualTo(2);
        assertThat(summary.last7Days()).hasSize(7);
    }

    private UserStudyRecord record(LocalDate date, int answered, int correct, int duration) {
        UserStudyRecord record = new UserStudyRecord();
        record.setStudyDate(date);
        record.setAnswerCount(answered);
        record.setCorrectCount(correct);
        record.setDurationSeconds(duration);
        return record;
    }
}



