package com.bingo.study.service.impl;

import com.bingo.study.service.StudyService;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.bingo.config.AppProperties;
import com.bingo.study.dto.HomeDtos;
import com.bingo.study.entity.UserStudyRecord;
import com.bingo.study.mapper.UserStudyRecordMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 按用户、自然日和题库聚合学习数据，并生成首页统计。考试用时使用 bank_id=0 的汇总行记录，避免把整场考试时间重复计入每个题库。
 *
 * @author tangsh
 * @since 2026-12-24
 */
@Service
public class StudyServiceImpl implements StudyService {
    private final UserStudyRecordMapper studyMapper;
    private final ZoneId zone;

    public StudyServiceImpl(UserStudyRecordMapper studyMapper, AppProperties properties) {
        this.studyMapper = studyMapper;
        this.zone = ZoneId.of(properties.study().zone());
    }

    @Transactional
    @Override
    public void recordPractice(Long userId, Long bankId, boolean correct, int durationSeconds) {
        studyMapper.upsert(userId, today(), bankId, 1, correct ? 1 : 0, Math.max(0, Math.min(durationSeconds, 600)));
    }

    @Transactional
    @Override
    public void recordExam(Long userId, List<Outcome> outcomes, int durationSeconds) {
        Map<Long, int[]> grouped = new HashMap<>();
        for (Outcome outcome : outcomes) {
            int[] counts = grouped.computeIfAbsent(outcome.bankId(), k -> new int[2]);
            counts[0]++;
            if (outcome.correct()) counts[1]++;
        }
        for (Map.Entry<Long, int[]> entry : grouped.entrySet()) {
            studyMapper.upsert(userId, today(), entry.getKey(), entry.getValue()[0], entry.getValue()[1], 0);
        }
        // 考试用时只写入 bank_id=0 的汇总行，题库维度仅累计题数和正确数，避免重复计时。
        if (durationSeconds > 0) {
            studyMapper.upsert(userId, today(), 0L, 0, 0, Math.max(0, Math.min(durationSeconds, 86400)));
        }
    }

    @Override

    public HomeDtos.StudySummary summary(Long userId) {
        List<UserStudyRecord> records = studyMapper.selectList(Wrappers.<UserStudyRecord>lambdaQuery()
                .eq(UserStudyRecord::getUserId, userId).orderByAsc(UserStudyRecord::getStudyDate));
        LocalDate today = today();
        List<HomeDtos.DailyStat> daily = records.stream().collect(Collectors.groupingBy(UserStudyRecord::getStudyDate))
                .entrySet().stream().sorted(Map.Entry.comparingByKey())
                .map(e -> daily(e.getKey(), e.getValue())).toList();
        Map<LocalDate, HomeDtos.DailyStat> byDate = daily.stream()
                .collect(Collectors.toMap(HomeDtos.DailyStat::date, Function.identity()));
        HomeDtos.DailyStat todayStat = byDate.getOrDefault(today, new HomeDtos.DailyStat(today, 0, 0, 0, 0));
        int answered = daily.stream().mapToInt(HomeDtos.DailyStat::answered).sum();
        int correct = daily.stream().mapToInt(HomeDtos.DailyStat::correct).sum();
        int duration = daily.stream().mapToInt(HomeDtos.DailyStat::durationSeconds).sum();
        // 固定补齐最近 7 个自然日，前端无需自行补零；没有学习记录的日期返回 0。
        List<HomeDtos.DailyStat> last7 = new ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            LocalDate date = today.minusDays(i);
            last7.add(byDate.getOrDefault(date, new HomeDtos.DailyStat(date, 0, 0, 0, 0)));
        }
        Set<LocalDate> activeDays = daily.stream().filter(d -> d.answered() > 0).map(HomeDtos.DailyStat::date)
                .collect(Collectors.toSet());
        // 今天尚未学习时允许从昨天开始计算连续天数，避免当天早上打开首页时断签。
        int streak = 0;
        LocalDate cursor = activeDays.contains(today) ? today : today.minusDays(1);
        while (activeDays.contains(cursor)) {
            streak++;
            cursor = cursor.minusDays(1);
        }
        return new HomeDtos.StudySummary(todayStat,
                new HomeDtos.Totals(answered, correct, accuracy(answered, correct), duration), last7, streak);
    }

    private HomeDtos.DailyStat daily(LocalDate date, List<UserStudyRecord> rows) {
        int answered = rows.stream().mapToInt(UserStudyRecord::getAnswerCount).sum();
        int correct = rows.stream().mapToInt(UserStudyRecord::getCorrectCount).sum();
        int duration = rows.stream().mapToInt(UserStudyRecord::getDurationSeconds).sum();
        return new HomeDtos.DailyStat(date, answered, correct, accuracy(answered, correct), duration);
    }

    private double accuracy(int answered, int correct) {
        return answered == 0 ? 0 : Math.round(correct * 10000.0 / answered) / 100.0;
    }

    private LocalDate today() {
        return LocalDate.now(zone);
    }
}











