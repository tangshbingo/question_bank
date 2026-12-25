package com.bingo.question.service;

import com.bingo.question.entity.Question;
import com.bingo.question.entity.QuestionOption;

import java.util.List;
import java.util.Set;

/**
 * 题目判定业务接口。
 *
 * @author tangsh
 * @since 2026-12-24
 */
public interface QuestionGradingService {
    List<QuestionOption> options(Long questionId);

    List<String> correctKeys(Long questionId);

    List<String> optionKeys(Long questionId);

    Grade grade(Long questionId, List<String> selectedKeys);

    Question requirePublished(Long questionId);

    Set<String> normalize(List<String> values);

    /** 判分结果：正确选项键和本次作答是否正确。 */
    record Grade(List<String> correctKeys, boolean correct) {
    }
}
