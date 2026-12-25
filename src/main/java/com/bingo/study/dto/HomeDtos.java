package com.bingo.study.dto;

import com.bingo.answer.dto.PracticeDtos;

import java.time.LocalDate;
import java.util.List;

/**
 * 首页、今日学习、连续学习天数和继续学习的数据传输对象。
 *
 * @author tangsh
 * @since 2026-12-24
 */
public final class HomeDtos {
    private HomeDtos() {
    }

    public record DailyStat(LocalDate date, int answered, int correct, double accuracy, int durationSeconds) {
    }

    public record Totals(int answered, int correct, double accuracy, int durationSeconds) {
    }

    public record StudySummary(DailyStat today, Totals totals, List<DailyStat> last7Days, int streakDays) {
    }

    public record ContinueItem(String type, Long id, String title, int answered, int total) {
    }

    public record HomeResponse(StudySummary study, ContinueItem continueLearning,
                               long unmasteredWrong, long collected,
                               List<PracticeDtos.AnswerHistoryItem> recentAnswers) {
    }
}





