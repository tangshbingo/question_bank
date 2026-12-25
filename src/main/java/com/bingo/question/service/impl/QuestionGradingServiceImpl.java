package com.bingo.question.service.impl;

import com.bingo.question.service.QuestionGradingService;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.bingo.common.enums.ContentStatus;
import com.bingo.common.error.BusinessException;
import com.bingo.question.entity.Question;
import com.bingo.question.entity.QuestionOption;
import com.bingo.question.mapper.QuestionMapper;
import com.bingo.question.mapper.QuestionOptionMapper;
import org.springframework.stereotype.Service;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * 题目判定的唯一入口。单选和判断要求完全匹配，多选要求所选选项集合与正确集合完全一致，不计算部分分。
 *
 * @author tangsh
 * @since 2026-12-24
 */
@Service
public class QuestionGradingServiceImpl implements QuestionGradingService {
    private final QuestionMapper questionMapper;
    private final QuestionOptionMapper optionMapper;

    public QuestionGradingServiceImpl(QuestionMapper questionMapper, QuestionOptionMapper optionMapper) {
        this.questionMapper = questionMapper;
        this.optionMapper = optionMapper;
    }

    @Override

    public List<QuestionOption> options(Long questionId) {
        return optionMapper.selectList(Wrappers.<QuestionOption>lambdaQuery()
                .eq(QuestionOption::getQuestionId, questionId)
                .orderByAsc(QuestionOption::getSortOrder, QuestionOption::getId));
    }

    @Override

    public List<String> correctKeys(Long questionId) {
        return options(questionId).stream().filter(o -> Boolean.TRUE.equals(o.getCorrect()))
                .map(QuestionOption::getOptionKey).sorted().toList();
    }

    @Override

    public List<String> optionKeys(Long questionId) {
        return options(questionId).stream().map(QuestionOption::getOptionKey).sorted().toList();
    }

    /**
     * 判分前先规范化选项顺序和大小写，因此多选题提交顺序不影响结果。
     */
    @Override
    public Grade grade(Long questionId, List<String> selectedKeys) {
        Set<String> selected = normalize(selectedKeys);
        List<String> correct = correctKeys(questionId);
        boolean correctAnswer = !selected.isEmpty() && selected.equals(new LinkedHashSet<>(correct));
        return new Grade(correct, correctAnswer);
    }

    @Override

    public Question requirePublished(Long questionId) {
        Question question = questionMapper.selectById(questionId);
        if (question == null || question.getStatus() != ContentStatus.PUBLISHED) {
            throw BusinessException.notFound("题目不存在或未发布");
        }
        return question;
    }

    /**
     * 去空、去重、转大写并排序，生成可稳定比较的选项集合。
     */
    @Override
    public Set<String> normalize(List<String> values) {
        Set<String> result = new LinkedHashSet<>();
        if (values != null) {
            values.stream().filter(v -> v != null && !v.isBlank())
                    .map(v -> v.trim().toUpperCase(Locale.ROOT)).sorted().forEach(result::add);
        }
        return result;
    }
}









