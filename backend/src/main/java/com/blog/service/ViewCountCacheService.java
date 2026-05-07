package com.blog.service;

import com.blog.constant.RedisKeyConstant;
import com.blog.mapper.ArticleMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@Service
public class ViewCountCacheService {

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    @Autowired
    private ArticleMapper articleMapper;

    private static final String LUA_GET_AND_DELETE = 
        "local count = redis.call('HGET', KEYS[1], ARGV[1]) " +
        "if count and tonumber(count) > 0 then " +
        "    redis.call('HDEL', KEYS[1], ARGV[1]) " +
        "    return tonumber(count) " +
        "else " +
        "    return 0 " +
        "end";

    private static final String LUA_DECREMENT_FIELD = 
        "local current = redis.call('HGET', KEYS[1], ARGV[1]) " +
        "if not current then " +
        "    return 0 " +
        "end " +
        "local delta = tonumber(ARGV[2]) " +
        "local remaining = tonumber(current) - delta " +
        "if remaining <= 0 then " +
        "    redis.call('HDEL', KEYS[1], ARGV[1]) " +
        "    return tonumber(current) " +
        "else " +
        "    redis.call('HSET', KEYS[1], ARGV[1], remaining) " +
        "    return delta " +
        "end";

    public void incrementViewCount(Long articleId) {
        String field = String.valueOf(articleId);
        Long currentCount = redisTemplate.opsForHash().increment(RedisKeyConstant.ARTICLE_VIEW_COUNT_HASH, field, 1);
        if (currentCount != null && currentCount >= RedisKeyConstant.VIEW_COUNT_SYNC_THRESHOLD) {
            syncSingleArticleViewCount(articleId);
        }
    }

    public int getCachedViewCount(Long articleId) {
        Object count = redisTemplate.opsForHash().get(RedisKeyConstant.ARTICLE_VIEW_COUNT_HASH, String.valueOf(articleId));
        return count != null ? ((Number) count).intValue() : 0;
    }

    public void syncSingleArticleViewCount(Long articleId) {
        String field = String.valueOf(articleId);
        try {
            DefaultRedisScript<Long> script = new DefaultRedisScript<>(LUA_GET_AND_DELETE, Long.class);
            Long count = redisTemplate.execute(script, Collections.singletonList(RedisKeyConstant.ARTICLE_VIEW_COUNT_HASH), field);
            if (count == null || count <= 0) {
                return;
            }
            articleMapper.incrementViewCountByDelta(articleId, count.intValue());
            log.info("单篇文章浏览量同步成功: articleId={}, count={}", articleId, count);
        } catch (Exception e) {
            log.error("单篇文章浏览量同步失败: articleId={}", articleId, e);
        }
    }

    public void syncAllViewCounts() {
        Map<Object, Object> entries = redisTemplate.opsForHash().entries(RedisKeyConstant.ARTICLE_VIEW_COUNT_HASH);
        if (entries == null || entries.isEmpty()) {
            return;
        }
        Map<Long, Integer> viewCounts = new HashMap<>();
        for (Map.Entry<Object, Object> entry : entries.entrySet()) {
            try {
                Long articleId = Long.parseLong((String) entry.getKey());
                int count = ((Number) entry.getValue()).intValue();
                if (count > 0) {
                    viewCounts.put(articleId, count);
                }
            } catch (NumberFormatException e) {
                log.warn("无效的文章ID格式: key={}", entry.getKey(), e);
            }
        }
        if (viewCounts.isEmpty()) {
            log.info("Redis为空，跳过同步");
            return;
        }
        DefaultRedisScript<Long> decrementScript = new DefaultRedisScript<>(LUA_DECREMENT_FIELD, Long.class);
        int successCount = 0;
        for (Map.Entry<Long, Integer> entry : viewCounts.entrySet()) {
            Long articleId = entry.getKey();
            int count = entry.getValue();
            String field = String.valueOf(articleId);
            try {
                Long actualSynced = redisTemplate.execute(decrementScript, 
                    Collections.singletonList(RedisKeyConstant.ARTICLE_VIEW_COUNT_HASH), 
                    field, String.valueOf(count));
                if (actualSynced != null && actualSynced > 0) {
                    articleMapper.incrementViewCountByDelta(articleId, actualSynced.intValue());
                    successCount++;
                }
            } catch (Exception e) {
                log.error("同步文章浏览量失败: articleId={}", articleId, e);
            }
        }
        log.info("批量同步浏览量完成: 共处理 {} 篇文章，成功 {} 篇", viewCounts.size(), successCount);
    }
}
