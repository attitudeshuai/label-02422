package com.blog.service;

import com.blog.mapper.ArticleMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.Set;

@Service
public class ArticleViewCountService {

    private static final Logger log = LoggerFactory.getLogger(ArticleViewCountService.class);

    private static final String VIEW_COUNT_KEY = "article:view_count";
    private static final int SYNC_THRESHOLD = 100;

    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    @Autowired
    private ArticleMapper articleMapper;

    public void incrementViewCount(Long articleId) {
        Long delta = stringRedisTemplate.opsForHash().increment(VIEW_COUNT_KEY, articleId.toString(), 1);
        if (delta != null && delta >= SYNC_THRESHOLD) {
            syncSingleArticle(articleId, delta);
        }
    }

    public int getViewCount(Long articleId, int dbViewCount) {
        Object obj = stringRedisTemplate.opsForHash().get(VIEW_COUNT_KEY, articleId.toString());
        if (obj == null) {
            return dbViewCount;
        }
        int redisDelta = Integer.parseInt(obj.toString());
        return dbViewCount + redisDelta;
    }

    public void syncAllToDB() {
        Map<Object, Object> entries = stringRedisTemplate.opsForHash().entries(VIEW_COUNT_KEY);
        if (entries.isEmpty()) {
            return;
        }
        Set<Object> keysToRemove = new java.util.HashSet<>();
        for (Map.Entry<Object, Object> entry : entries.entrySet()) {
            Long articleId = Long.valueOf(entry.getKey().toString());
            int delta = Integer.parseInt(entry.getValue().toString());
            if (delta > 0) {
                try {
                    articleMapper.incrementViewCountByDelta(articleId, delta);
                    keysToRemove.add(entry.getKey());
                } catch (Exception e) {
                    log.error("同步文章浏览量失败, articleId={}, delta={}", articleId, delta, e);
                }
            } else {
                keysToRemove.add(entry.getKey());
            }
        }
        if (!keysToRemove.isEmpty()) {
            stringRedisTemplate.opsForHash().delete(VIEW_COUNT_KEY, keysToRemove.toArray());
        }
        log.info("浏览量批量同步完成, 共处理 {} 条", keysToRemove.size());
    }

    private void syncSingleArticle(Long articleId, Long delta) {
        try {
            articleMapper.incrementViewCountByDelta(articleId, delta.intValue());
            stringRedisTemplate.opsForHash().delete(VIEW_COUNT_KEY, articleId.toString());
        } catch (Exception e) {
            log.error("同步文章浏览量失败, articleId={}, delta={}", articleId, delta, e);
        }
    }
}
