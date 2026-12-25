package com.bingo;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 答题与考试单体应用入口。
 *
 * @author tangsh
 * @since 2026-12-24
 */
@EnableScheduling
@ConfigurationPropertiesScan
@MapperScan({
        "com.bingo.answer.mapper",
        "com.bingo.bank.mapper",
        "com.bingo.category.mapper",
        "com.bingo.collect.mapper",
        "com.bingo.exam.mapper",
        "com.bingo.question.mapper",
        "com.bingo.study.mapper",
        "com.bingo.user.mapper",
        "com.bingo.wrong.mapper"
})
@SpringBootApplication
public class QuestionBankApplication {
    public static void main(String[] args) {
        SpringApplication.run(QuestionBankApplication.class, args);
    }
}






