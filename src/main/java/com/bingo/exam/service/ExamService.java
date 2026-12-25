package com.bingo.exam.service;

import com.bingo.common.api.PageResponse;
import com.bingo.common.enums.ContentStatus;
import com.bingo.exam.dto.ExamDtos;

/**
 * 考试业务接口：试卷维护、开考、答案保存、交卷评分和成绩报告。
 *
 * @author tangsh
 * @since 2026-12-24
 */
public interface ExamService {
    PageResponse<ExamDtos.PaperSummary> publicPapers(long page, long size);

    ExamDtos.PaperSummary publicPaper(Long id);

    PageResponse<ExamDtos.PaperSummary> adminPapers(long page, long size);

    ExamDtos.PaperAdminView adminPaper(Long id);

    ExamDtos.PaperAdminView createPaper(ExamDtos.PaperRequest request);

    ExamDtos.PaperAdminView updatePaper(Long id, ExamDtos.PaperRequest request);

    ExamDtos.PaperSummary updatePaperStatus(Long id, ContentStatus status);

    void deletePaper(Long id);

    ExamDtos.ExamSessionView start(Long paperId);

    ExamDtos.ExamSessionView getSession(Long recordId);

    ExamDtos.ExamSessionView saveAnswer(Long recordId, ExamDtos.SaveAnswerRequest request);

    ExamDtos.ExamReport submit(Long recordId);

    ExamDtos.ExamReport getReport(Long recordId);

    void autoGradeExpired();
}
