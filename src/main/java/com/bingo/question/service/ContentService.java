package com.bingo.question.service;

import com.bingo.bank.entity.QuestionBank;
import com.bingo.common.api.PageResponse;
import com.bingo.common.enums.ContentStatus;
import com.bingo.common.enums.QuestionType;
import com.bingo.question.dto.ContentDtos.*;
import com.bingo.question.entity.Question;
import com.bingo.question.entity.QuestionOption;

import java.util.List;

/**
 * 题库内容业务接口：公开查询、题库分类维护和题目生命周期管理。
 *
 * @author tangsh
 * @since 2026-12-24
 */
public interface ContentService {
    PageResponse<BankView> publicBanks(String keyword, long page, long size);

    BankView publicBank(Long id);

    List<CategoryView> publicCategories(Long bankId);

    PageResponse<QuestionPublicView> publicQuestions(Long bankId, Long categoryId, QuestionType type,
                                                      Integer difficulty, String keyword, long page, long size);

    QuestionPublicView publicQuestion(Long id);

    PageResponse<BankView> adminBanks(long page, long size);

    BankView createBank(BankRequest request);

    BankView updateBank(Long id, BankRequest request);

    BankView updateBankStatus(Long id, ContentStatus status);

    void deleteBank(Long id);

    List<CategoryView> adminCategories(Long bankId);

    CategoryView createCategory(CategoryRequest request);

    CategoryView updateCategory(Long id, CategoryRequest request);

    void deleteCategory(Long id);

    PageResponse<QuestionAdminView> adminQuestions(Long bankId, Long categoryId, QuestionType type,
                                                    ContentStatus status, String keyword, long page, long size);

    QuestionAdminView adminQuestion(Long id);

    QuestionAdminView createQuestion(QuestionRequest request);

    QuestionAdminView updateQuestion(Long id, QuestionRequest request);

    QuestionAdminView cloneQuestion(Long id);

    QuestionAdminView updateQuestionStatus(Long id, ContentStatus status);

    void deleteQuestion(Long id);

    QuestionPublicView publicQuestionView(Question question);

    QuestionPublicView publicQuestionView(Long id);

    List<PublicOption> publicOptions(Long questionId);

    List<QuestionOption> options(Long questionId);

    Question requireQuestion(Long id);

    QuestionBank requireBank(Long id);
}
