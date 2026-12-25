package com.bingo.question.dto;

import com.bingo.common.enums.ContentStatus;
import com.bingo.common.enums.QuestionType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * 题库、分类、题目和选项的公开视图及后台维护请求对象。
 *
 * @author tangsh
 * @since 2026-12-24
 */
public final class ContentDtos {
    private ContentDtos() {
    }

    public record BankRequest(@NotBlank @Size(max = 120) String name, String description,
                              @Size(max = 500) String coverUrl, Integer sortOrder) {
    }

    public record BankView(Long id, String name, String description, String coverUrl,
                           ContentStatus status, int sortOrder, OffsetDateTime createdAt) {
    }

    public record CategoryRequest(@NotNull Long bankId, Long parentId, @NotBlank @Size(max = 120) String name,
                                  @Size(max = 60) String code, Integer sortOrder) {
    }

    public record CategoryView(Long id, Long bankId, Long parentId, String name, String code,
                               int sortOrder, List<CategoryView> children) {
    }

    public record OptionInput(@NotBlank @Size(max = 20) String optionKey, @NotBlank String content,
                              @NotNull Boolean correct) {
    }

    public record QuestionRequest(@NotNull Long bankId, @NotNull Long categoryId, @NotNull QuestionType type,
                                  @NotBlank String stem, String analysis,
                                  @Min(1) @Max(5) Integer difficulty,
                                  @NotEmpty @Valid List<OptionInput> options) {
    }

    public record PublicOption(String optionKey, String content) {
    }

    public record QuestionPublicView(Long id, Long bankId, Long categoryId, QuestionType type, String stem,
                                     int difficulty, List<PublicOption> options, boolean collected) {
    }

    public record QuestionAdminView(Long id, Long bankId, Long categoryId, QuestionType type, String stem,
                                    String analysis, int difficulty, ContentStatus status,
                                    List<OptionInput> options, OffsetDateTime updatedAt) {
    }

    public record StatusRequest(@NotNull ContentStatus status) {
    }
}





