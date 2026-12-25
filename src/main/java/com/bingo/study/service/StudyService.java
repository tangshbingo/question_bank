package com.bingo.study.service;

import com.bingo.study.dto.HomeDtos;

import java.util.List;

/**
 * 学习统计业务接口。
 *
 * @author tangsh
 * @since 2026-12-24
 */
public interface StudyService {
    void recordPractice(Long userId, Long bankId, boolean correct, int durationSeconds);

    void recordExam(Long userId, List<Outcome> outcomes, int durationSeconds);

    HomeDtos.StudySummary summary(Long userId);

    /** 单题考试结果，用于按题库聚合学习统计。 */
    record Outcome(Long questionId, Long bankId, boolean correct) {
    }
}

