package com.bingo.collect.store;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.bingo.collect.entity.UserCollect;
import com.bingo.collect.mapper.UserCollectMapper;
import com.bingo.common.util.JsonUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Duration;
import java.util.List;

/**
 * 用户收藏题目 ID 的 Redis 缓存访问组件。
 * Redis 保存每个用户收藏的题目 ID 列表，数据库 user_collect 继续作为持久化数据源；
 * Redis 不可用时自动回退数据库，不影响收藏接口和题目详情查询。
 *
 * @author tangsh
 * @since 2026-12-25
 */
@Component
public class UserCollectionStore {
    /** Redis 键前缀：user:collect:ids:{userId}。 */
    private static final String KEY_PREFIX = "user:collect:ids:";

    /** 收藏 ID 缓存有效期，数据库更新后会在事务提交后刷新缓存。 */
    private static final Duration CACHE_TTL = Duration.ofHours(24);

    /** 缓存异常日志记录器。 */
    private static final Logger log = LoggerFactory.getLogger(UserCollectionStore.class);

    private final StringRedisTemplate redis;
    private final UserCollectMapper collectMapper;
    private final JsonUtils json;

    public UserCollectionStore(StringRedisTemplate redis, UserCollectMapper collectMapper, JsonUtils json) {
        this.redis = redis;
        this.collectMapper = collectMapper;
        this.json = json;
    }

    /** 读取用户收藏的题目 ID，优先 Redis，未命中时从数据库加载并回填缓存。 */
    public List<Long> getCollectedIds(Long userId) {
        if (userId == null) return List.of();
        String key = key(userId);
        try {
            String cached = redis.opsForValue().get(key);
            if (cached != null) return json.longList(cached);
        } catch (RuntimeException ex) {
            log.error("Redis collection cache read failed userId={} exception={}", userId, ex.getClass().getSimpleName());
        }

        List<Long> ids = loadFromDatabase(userId);
        writeCache(userId, ids);
        return ids;
    }

    /** 判断某道题是否已被用户收藏。 */
    public boolean isCollected(Long userId, Long questionId) {
        return userId != null && questionId != null && getCollectedIds(userId).contains(questionId);
    }

    /** 在数据库事务提交后把新增收藏写入已存在的 Redis 缓存。 */
    public void addAfterCommit(Long userId, Long questionId) {
        runAfterCommit(userId, () -> updateExistingCache(userId, questionId, true));
    }

    /** 在数据库事务提交后从已存在的 Redis 缓存移除取消收藏的题目。 */
    public void removeAfterCommit(Long userId, Long questionId) {
        runAfterCommit(userId, () -> updateExistingCache(userId, questionId, false));
    }

    private void runAfterCommit(Long userId, Runnable action) {
        if (userId == null) return;
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    action.run();
                }
            });
        } else {
            action.run();
        }
    }

    private void updateExistingCache(Long userId, Long questionId, boolean add) {
        if (questionId == null) return;
        String key = key(userId);
        try {
            String cached = redis.opsForValue().get(key);
            // 缓存尚未建立时不做不完整更新，下一次读取会从数据库一次性回填。
            if (cached == null) return;
            List<Long> ids = new java.util.ArrayList<>(json.longList(cached));
            ids.remove(questionId);
            if (add) ids.add(0, questionId);
            writeCache(userId, ids);
        } catch (RuntimeException ex) {
            log.error("Redis collection cache update failed userId={} exception={}", userId, ex.getClass().getSimpleName());
        }
    }

    private List<Long> loadFromDatabase(Long userId) {
        return collectMapper.selectList(Wrappers.<UserCollect>lambdaQuery()
                        .eq(UserCollect::getUserId, userId).orderByDesc(UserCollect::getCreatedAt))
                .stream().map(UserCollect::getQuestionId).toList();
    }

    private void writeCache(Long userId, List<Long> ids) {
        try {
            redis.opsForValue().set(key(userId), json.write(ids), CACHE_TTL);
        } catch (RuntimeException ex) {
            log.error("Redis collection cache write failed userId={} exception={}", userId, ex.getClass().getSimpleName());
        }
    }

    private String key(Long userId) {
        return KEY_PREFIX + userId;
    }
}


