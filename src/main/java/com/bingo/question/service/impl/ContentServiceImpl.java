package com.bingo.question.service.impl;

import com.bingo.question.service.ContentService;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.bingo.bank.entity.QuestionBank;
import com.bingo.bank.mapper.QuestionBankMapper;
import com.bingo.category.entity.QuestionCategory;
import com.bingo.category.mapper.QuestionCategoryMapper;
import com.bingo.common.api.PageResponse;
import com.bingo.common.enums.ContentStatus;
import com.bingo.common.enums.QuestionType;
import com.bingo.common.error.BusinessException;
import com.bingo.collect.store.UserCollectionStore;
import com.bingo.common.security.SecurityUtils;
import com.bingo.question.dto.ContentDtos.*;
import com.bingo.question.entity.Question;
import com.bingo.question.entity.QuestionOption;
import com.bingo.question.mapper.QuestionMapper;
import com.bingo.question.mapper.QuestionOptionMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.OffsetDateTime;
import java.util.*;

/**
 * 题库、分类章节和题目的公开查询与后台维护。已发布题目保持不可变；需要纠错时先归档再复制为新草稿，保证历史记录和进行中的考试不受影响。
 *
 * @author tangsh
 * @since 2026-12-24
 */
@Service
public class ContentServiceImpl implements ContentService {
    private final QuestionBankMapper bankMapper;
    private final QuestionCategoryMapper categoryMapper;
    private final QuestionMapper questionMapper;
    private final QuestionOptionMapper optionMapper;
    private final UserCollectionStore collectionStore;

    public ContentServiceImpl(QuestionBankMapper bankMapper, QuestionCategoryMapper categoryMapper,
                          QuestionMapper questionMapper, QuestionOptionMapper optionMapper,
                          UserCollectionStore collectionStore) {
        this.bankMapper = bankMapper;
        this.categoryMapper = categoryMapper;
        this.questionMapper = questionMapper;
        this.optionMapper = optionMapper;
        this.collectionStore = collectionStore;
    }

    @Override

    public PageResponse<BankView> publicBanks(String keyword, long page, long size) {
        LambdaQueryWrapper<QuestionBank> query = Wrappers.<QuestionBank>lambdaQuery()
                .eq(QuestionBank::getStatus, ContentStatus.PUBLISHED)
                .like(StringUtils.hasText(keyword), QuestionBank::getName, keyword)
                .orderByAsc(QuestionBank::getSortOrder).orderByDesc(QuestionBank::getId);
        Page<QuestionBank> result = bankMapper.selectPage(page(page, size), query);
        return PageResponse.of(result.getRecords().stream().map(this::bankView).toList(),
                result.getTotal(), result.getCurrent(), result.getSize());
    }

    @Override

    public BankView publicBank(Long id) {
        QuestionBank bank = requirePublishedBank(id);
        return bankView(bank);
    }

    @Override

    public List<CategoryView> publicCategories(Long bankId) {
        requirePublishedBank(bankId);
        return categoryTree(bankId);
    }

    @Override

    public PageResponse<QuestionPublicView> publicQuestions(Long bankId, Long categoryId, QuestionType type,
                                                            Integer difficulty, String keyword, long page, long size) {
        LambdaQueryWrapper<Question> query = Wrappers.<Question>lambdaQuery()
                .eq(Question::getStatus, ContentStatus.PUBLISHED)
                .eq(bankId != null, Question::getBankId, bankId)
                .eq(categoryId != null, Question::getCategoryId, categoryId)
                .eq(type != null, Question::getType, type)
                .eq(difficulty != null, Question::getDifficulty, difficulty)
                .like(StringUtils.hasText(keyword), Question::getStem, keyword)
                .last("ORDER BY CASE type WHEN 'JUDGE' THEN 1 WHEN 'SINGLE' THEN 2 WHEN 'MULTIPLE' THEN 3 ELSE 4 END, id ASC");
        Page<Question> result = questionMapper.selectPage(page(page, size), query);
        return PageResponse.of(result.getRecords().stream().map(this::publicQuestionView).toList(),
                result.getTotal(), result.getCurrent(), result.getSize());
    }

    @Override

    public QuestionPublicView publicQuestion(Long id) {
        Question question = questionMapper.selectById(id);
        if (question == null || question.getStatus() != ContentStatus.PUBLISHED) {
            throw BusinessException.notFound("题目不存在或未发布");
        }
        return publicQuestionView(question);
    }

    @Override

    public PageResponse<BankView> adminBanks(long page, long size) {
        Page<QuestionBank> result = bankMapper.selectPage(page(page, size),
                Wrappers.<QuestionBank>lambdaQuery().orderByAsc(QuestionBank::getSortOrder).orderByDesc(QuestionBank::getId));
        return PageResponse.of(result.getRecords().stream().map(this::bankView).toList(),
                result.getTotal(), result.getCurrent(), result.getSize());
    }

    @Transactional
    @Override
    public BankView createBank(BankRequest request) {
        QuestionBank bank = new QuestionBank();
        apply(bank, request);
        bank.setStatus(ContentStatus.DRAFT);
        OffsetDateTime now = OffsetDateTime.now();
        bank.setCreatedAt(now);
        bank.setUpdatedAt(now);
        bankMapper.insert(bank);
        return bankView(bank);
    }

    @Transactional
    @Override
    public BankView updateBank(Long id, BankRequest request) {
        QuestionBank bank = requireBank(id);
        apply(bank, request);
        bank.setUpdatedAt(OffsetDateTime.now());
        bankMapper.updateById(bank);
        return bankView(bank);
    }

    @Transactional
    @Override
    public BankView updateBankStatus(Long id, ContentStatus status) {
        QuestionBank bank = requireBank(id);
        bank.setStatus(status);
        bank.setUpdatedAt(OffsetDateTime.now());
        bankMapper.updateById(bank);
        return bankView(bank);
    }

    @Transactional
    @Override
    public void deleteBank(Long id) {
        QuestionBank bank = requireBank(id);
        if (bank.getStatus() == ContentStatus.PUBLISHED) {
            throw BusinessException.conflict("已发布题库需先归档");
        }
        if (categoryMapper.selectCount(Wrappers.<QuestionCategory>lambdaQuery().eq(QuestionCategory::getBankId, id)) > 0) {
            throw BusinessException.conflict("题库下仍有分类，无法删除");
        }
        bankMapper.deleteById(id);
    }

    @Override

    public List<CategoryView> adminCategories(Long bankId) {
        if (bankId == null) throw BusinessException.badRequest("bankId 不能为空");
        requireBank(bankId);
        return categoryTree(bankId);
    }

    @Transactional
    @Override
    public CategoryView createCategory(CategoryRequest request) {
        QuestionBank bank = requireBank(request.bankId());
        QuestionCategory category = new QuestionCategory();
        apply(category, request, bank);
        OffsetDateTime now = OffsetDateTime.now();
        category.setCreatedAt(now);
        category.setUpdatedAt(now);
        categoryMapper.insert(category);
        return categoryView(category, List.of());
    }

    @Transactional
    @Override
    public CategoryView updateCategory(Long id, CategoryRequest request) {
        QuestionCategory category = requireCategory(id);
        QuestionBank bank = requireBank(request.bankId());
        if (request.parentId() != null) {
            // 父节点必须属于同一题库，并检查整条祖先链，防止把分类移动到自己的后代下。
            if (Objects.equals(request.parentId(), id)) throw BusinessException.badRequest("分类不能以自身为父节点");
            QuestionCategory parent = requireCategory(request.parentId());
            if (!Objects.equals(parent.getBankId(), bank.getId()))
                throw BusinessException.badRequest("父分类不属于同一题库");
            if (isDescendant(id, parent)) throw BusinessException.badRequest("分类层级不能形成循环");
        }
        apply(category, request, bank);
        category.setUpdatedAt(OffsetDateTime.now());
        categoryMapper.updateById(category);
        return categoryView(category, List.of());
    }

    @Transactional
    @Override
    public void deleteCategory(Long id) {
        requireCategory(id);
        if (categoryMapper.selectCount(Wrappers.<QuestionCategory>lambdaQuery().eq(QuestionCategory::getParentId, id)) > 0) {
            throw BusinessException.conflict("分类下仍有子章节");
        }
        if (questionMapper.selectCount(Wrappers.<Question>lambdaQuery().eq(Question::getCategoryId, id)) > 0) {
            throw BusinessException.conflict("分类下仍有题目");
        }
        categoryMapper.deleteById(id);
    }

    @Override

    public PageResponse<QuestionAdminView> adminQuestions(Long bankId, Long categoryId, QuestionType type,
                                                          ContentStatus status, String keyword, long page, long size) {
        LambdaQueryWrapper<Question> query = Wrappers.<Question>lambdaQuery()
                .eq(bankId != null, Question::getBankId, bankId)
                .eq(categoryId != null, Question::getCategoryId, categoryId)
                .eq(type != null, Question::getType, type)
                .eq(status != null, Question::getStatus, status)
                .like(StringUtils.hasText(keyword), Question::getStem, keyword)
                .last("ORDER BY CASE type WHEN 'JUDGE' THEN 1 WHEN 'SINGLE' THEN 2 WHEN 'MULTIPLE' THEN 3 ELSE 4 END, id ASC");
        Page<Question> result = questionMapper.selectPage(page(page, size), query);
        return PageResponse.of(result.getRecords().stream().map(this::adminQuestionView).toList(),
                result.getTotal(), result.getCurrent(), result.getSize());
    }

    @Override

    public QuestionAdminView adminQuestion(Long id) {
        return adminQuestionView(requireQuestion(id));
    }

    @Transactional
    @Override
    public QuestionAdminView createQuestion(QuestionRequest request) {
        validateQuestion(request);
        requireBank(request.bankId());
        requireCategoryForBank(request.categoryId(), request.bankId());
        Question question = new Question();
        apply(question, request);
        question.setStatus(ContentStatus.DRAFT);
        question.setCreatedBy(SecurityUtils.currentUserId());
        OffsetDateTime now = OffsetDateTime.now();
        question.setCreatedAt(now);
        question.setUpdatedAt(now);
        questionMapper.insert(question);
        replaceOptions(question.getId(), request.options());
        return adminQuestionView(question);
    }

    @Transactional
    @Override
    public QuestionAdminView updateQuestion(Long id, QuestionRequest request) {
        Question question = requireQuestion(id);
        // 题目一旦发布就作为练习、考试和历史报告的共同快照，不允许原地修改答案内容。
        if (question.getStatus() != ContentStatus.DRAFT) {
            throw BusinessException.conflict("已发布或已归档题目不可修改，请复制为新题");
        }
        validateQuestion(request);
        requireBank(request.bankId());
        requireCategoryForBank(request.categoryId(), request.bankId());
        apply(question, request);
        question.setUpdatedAt(OffsetDateTime.now());
        questionMapper.updateById(question);
        replaceOptions(id, request.options());
        return adminQuestionView(question);
    }

    @Transactional
    @Override
    public QuestionAdminView cloneQuestion(Long id) {
        Question source = requireQuestion(id);
        Question clone = new Question();
        clone.setBankId(source.getBankId());
        clone.setCategoryId(source.getCategoryId());
        clone.setType(source.getType());
        clone.setStem(source.getStem());
        clone.setAnalysis(source.getAnalysis());
        clone.setDifficulty(source.getDifficulty());
        clone.setStatus(ContentStatus.DRAFT);
        clone.setCreatedBy(SecurityUtils.currentUserId());
        OffsetDateTime now = OffsetDateTime.now();
        clone.setCreatedAt(now);
        clone.setUpdatedAt(now);
        questionMapper.insert(clone);
        List<OptionInput> options = options(source.getId()).stream()
                .map(o -> new OptionInput(o.getOptionKey(), o.getContent(), o.getCorrect())).toList();
        replaceOptions(clone.getId(), options);
        return adminQuestionView(clone);
    }

    @Transactional
    @Override
    public QuestionAdminView updateQuestionStatus(Long id, ContentStatus status) {
        Question question = requireQuestion(id);
        if (status == ContentStatus.PUBLISHED) {
            validateQuestion(toRequest(question));
            if (question.getStatus() != ContentStatus.DRAFT) {
                throw BusinessException.conflict("只有草稿题目可以发布");
            }
            QuestionBank bank = requireBank(question.getBankId());
            if (bank.getStatus() != ContentStatus.PUBLISHED) {
                throw BusinessException.conflict("请先发布所属题库");
            }
        } else if (status == ContentStatus.ARCHIVED) {
            if (question.getStatus() == ContentStatus.DRAFT) {
                throw BusinessException.conflict("草稿题目无需归档");
            }
        } else if (question.getStatus() != ContentStatus.DRAFT) {
            throw BusinessException.conflict("已发布题目不能退回草稿");
        }
        question.setStatus(status);
        question.setUpdatedAt(OffsetDateTime.now());
        questionMapper.updateById(question);
        return adminQuestionView(question);
    }

    @Transactional
    @Override
    public void deleteQuestion(Long id) {
        Question question = requireQuestion(id);
        if (question.getStatus() != ContentStatus.DRAFT) {
            throw BusinessException.conflict("只有草稿题目可以删除");
        }
        questionMapper.deleteById(id);
    }

    @Override

    public QuestionPublicView publicQuestionView(Question question) {
        var currentUser = SecurityUtils.currentUserOrNull();
        boolean collected = currentUser != null
                && collectionStore.isCollected(currentUser.id(), question.getId());
        return new QuestionPublicView(question.getId(), question.getBankId(), question.getCategoryId(),
                question.getType(), question.getStem(), question.getDifficulty(), publicOptions(question.getId()),
                collected);
    }

    @Override

    public QuestionPublicView publicQuestionView(Long id) {
        return publicQuestionView(requireQuestion(id));
    }

    @Override

    public List<PublicOption> publicOptions(Long questionId) {
        return options(questionId).stream().map(o -> new PublicOption(o.getOptionKey(), o.getContent())).toList();
    }

    @Override

    public List<QuestionOption> options(Long questionId) {
        return optionMapper.selectList(Wrappers.<QuestionOption>lambdaQuery()
                .eq(QuestionOption::getQuestionId, questionId)
                .orderByAsc(QuestionOption::getSortOrder, QuestionOption::getId));
    }

    @Override

    public Question requireQuestion(Long id) {
        Question question = questionMapper.selectById(id);
        if (question == null) throw BusinessException.notFound("题目不存在");
        return question;
    }

    @Override

    public QuestionBank requireBank(Long id) {
        QuestionBank bank = bankMapper.selectById(id);
        if (bank == null) throw BusinessException.notFound("题库不存在");
        return bank;
    }

    private QuestionBank requirePublishedBank(Long id) {
        QuestionBank bank = requireBank(id);
        if (bank.getStatus() != ContentStatus.PUBLISHED) throw BusinessException.notFound("题库不存在或未发布");
        return bank;
    }

    private QuestionCategory requireCategory(Long id) {
        QuestionCategory category = categoryMapper.selectById(id);
        if (category == null) throw BusinessException.notFound("分类不存在");
        return category;
    }

    private void requireCategoryForBank(Long categoryId, Long bankId) {
        QuestionCategory category = requireCategory(categoryId);
        if (!Objects.equals(category.getBankId(), bankId)) throw BusinessException.badRequest("分类不属于所选题库");
    }

    private void apply(QuestionBank bank, BankRequest request) {
        bank.setName(request.name().trim());
        bank.setDescription(request.description());
        bank.setCoverUrl(request.coverUrl());
        bank.setSortOrder(request.sortOrder() == null ? 0 : request.sortOrder());
    }

    private void apply(QuestionCategory category, CategoryRequest request, QuestionBank bank) {
        if (!Objects.equals(bank.getId(), request.bankId())) throw BusinessException.badRequest("题库不匹配");
        category.setBankId(request.bankId());
        category.setParentId(request.parentId());
        category.setName(request.name().trim());
        category.setCode(StringUtils.hasText(request.code()) ? request.code().trim() : null);
        category.setSortOrder(request.sortOrder() == null ? 0 : request.sortOrder());
    }

    private void apply(Question question, QuestionRequest request) {
        question.setBankId(request.bankId());
        question.setCategoryId(request.categoryId());
        question.setType(request.type());
        question.setStem(request.stem().trim());
        question.setAnalysis(request.analysis());
        question.setDifficulty(request.difficulty() == null ? 2 : request.difficulty());
    }

    private void validateQuestion(QuestionRequest request) {
        if (request.options() == null || request.options().isEmpty())
            throw BusinessException.badRequest("题目至少需要一个选项");
        Set<String> keys = new HashSet<>();
        long correct = request.options().stream().filter(o -> Boolean.TRUE.equals(o.correct())).count();
        for (OptionInput option : request.options()) {
            String key = option.optionKey().trim().toUpperCase(Locale.ROOT);
            if (!keys.add(key)) throw BusinessException.badRequest("选项键不能重复");
            if (option.content().isBlank()) throw BusinessException.badRequest("选项内容不能为空");
        }
        // 按题型校验选项数量和正确项数量，保证后续判分逻辑不需要处理非法题目。
        switch (request.type()) {
            case SINGLE -> {
                if (request.options().size() < 2 || correct != 1)
                    throw BusinessException.badRequest("单选题至少两个选项且必须恰有一个正确选项");
            }
            case MULTIPLE -> {
                if (request.options().size() < 2 || correct < 2)
                    throw BusinessException.badRequest("多选题至少两个选项且至少两个正确选项");
            }
            case JUDGE -> {
                if (request.options().size() != 2 || correct != 1 || !keys.equals(Set.of("TRUE", "FALSE"))) {
                    throw BusinessException.badRequest("判断题必须包含 TRUE/FALSE 两个选项且恰有一个正确选项");
                }
            }
        }
    }

    /**
     * 草稿题目修改选项时先删后建，选项键统一转大写并重新生成展示顺序。
     */
    private void replaceOptions(Long questionId, List<OptionInput> inputs) {
        optionMapper.delete(Wrappers.<QuestionOption>lambdaQuery().eq(QuestionOption::getQuestionId, questionId));
        int order = 1;
        for (OptionInput input : inputs) {
            QuestionOption option = new QuestionOption();
            option.setQuestionId(questionId);
            option.setOptionKey(input.optionKey().trim().toUpperCase(Locale.ROOT));
            option.setContent(input.content().trim());
            option.setCorrect(input.correct());
            option.setSortOrder(order++);
            optionMapper.insert(option);
        }
    }

    private QuestionRequest toRequest(Question question) {
        List<OptionInput> options = options(question.getId()).stream()
                .map(o -> new OptionInput(o.getOptionKey(), o.getContent(), o.getCorrect())).toList();
        return new QuestionRequest(question.getBankId(), question.getCategoryId(), question.getType(), question.getStem(),
                question.getAnalysis(), question.getDifficulty(), options);
    }

    private QuestionAdminView adminQuestionView(Question question) {
        List<OptionInput> options = options(question.getId()).stream()
                .map(o -> new OptionInput(o.getOptionKey(), o.getContent(), o.getCorrect())).toList();
        return new QuestionAdminView(question.getId(), question.getBankId(), question.getCategoryId(), question.getType(),
                question.getStem(), question.getAnalysis(), question.getDifficulty(), question.getStatus(), options,
                question.getUpdatedAt());
    }

    private BankView bankView(QuestionBank bank) {
        return new BankView(bank.getId(), bank.getName(), bank.getDescription(), bank.getCoverUrl(), bank.getStatus(),
                bank.getSortOrder(), bank.getCreatedAt());
    }

    /**
     * 将数据库中的平铺分类记录组装成按 sortOrder 排序的树。
     */
    private List<CategoryView> categoryTree(Long bankId) {
        List<QuestionCategory> categories = categoryMapper.selectList(Wrappers.<QuestionCategory>lambdaQuery()
                .eq(QuestionCategory::getBankId, bankId).orderByAsc(QuestionCategory::getSortOrder, QuestionCategory::getId));
        Map<Long, List<QuestionCategory>> byParent = new LinkedHashMap<>();
        for (QuestionCategory category : categories) {
            byParent.computeIfAbsent(category.getParentId(), k -> new ArrayList<>()).add(category);
        }
        return buildCategoryNodes(null, byParent);
    }

    private List<CategoryView> buildCategoryNodes(Long parentId, Map<Long, List<QuestionCategory>> byParent) {
        return byParent.getOrDefault(parentId, List.of()).stream()
                .map(c -> categoryView(c, buildCategoryNodes(c.getId(), byParent))).toList();
    }

    private CategoryView categoryView(QuestionCategory category, List<CategoryView> children) {
        return new CategoryView(category.getId(), category.getBankId(), category.getParentId(), category.getName(),
                category.getCode(), category.getSortOrder(), children);
    }

    private boolean isDescendant(Long categoryId, QuestionCategory candidateParent) {
        QuestionCategory cursor = candidateParent;
        Set<Long> visited = new HashSet<>();
        while (cursor != null && visited.add(cursor.getId())) {
            if (Objects.equals(cursor.getId(), categoryId)) return true;
            cursor = cursor.getParentId() == null ? null : categoryMapper.selectById(cursor.getParentId());
        }
        return false;
    }

    private <T> Page<T> page(long page, long size) {
        return new Page<>(Math.max(1, page), Math.min(100, Math.max(1, size)));
    }
}

















