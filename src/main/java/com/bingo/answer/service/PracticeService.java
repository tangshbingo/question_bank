package com.bingo.answer.service;

import com.bingo.answer.dto.PracticeDtos;

/**
 * 练习业务接口：定义练习会话创建、进度查询、逐题提交和结束操作。
 *
 * @author tangsh
 * @since 2026-12-24
 */
public interface PracticeService {
    PracticeDtos.SessionView start(PracticeDtos.StartRequest request);

    PracticeDtos.SessionView get(Long id);

    PracticeDtos.Feedback submit(Long sessionId, PracticeDtos.SubmitRequest request);

    PracticeDtos.SessionView finish(Long id);
}
