package com.bingo.question.service;

import com.bingo.question.entity.QuestionOption;
import com.bingo.question.mapper.QuestionMapper;
import com.bingo.question.mapper.QuestionOptionMapper;
import com.bingo.question.service.impl.QuestionGradingServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * QuestionGradingServiceTest 测试类。
 *
 * @author tangsh
 * @since 2026-12-24
 */
class QuestionGradingServiceTest {
    private QuestionOptionMapper optionMapper;
    private QuestionGradingService service;

    @BeforeEach
    void setUp() {
        optionMapper = mock(QuestionOptionMapper.class);
        service = new QuestionGradingServiceImpl(mock(QuestionMapper.class), optionMapper);
        when(optionMapper.selectList(any())).thenReturn(List.of(
                option(1L, "A", true), option(1L, "B", false), option(1L, "C", true)));
    }

    @Test
    void multipleChoiceRequiresExactSetRegardlessOfInputOrder() {
        var grade = service.grade(1L, List.of("c", "A"));
        assertThat(grade.correct()).isTrue();
        assertThat(grade.correctKeys()).containsExactly("A", "C");
    }

    @Test
    void partialMultipleChoiceIsIncorrect() {
        assertThat(service.grade(1L, List.of("A")).correct()).isFalse();
    }

    @Test
    void emptyAnswerIsIncorrect() {
        assertThat(service.grade(1L, List.of()).correct()).isFalse();
    }

    private QuestionOption option(Long questionId, String key, boolean correct) {
        QuestionOption option = new QuestionOption();
        option.setQuestionId(questionId);
        option.setOptionKey(key);
        option.setCorrect(correct);
        return option;
    }
}



