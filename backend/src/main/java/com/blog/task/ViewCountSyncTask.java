package com.blog.task;

import com.blog.constant.RedisKeyConstant;
import com.blog.service.ViewCountCacheService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

@Slf4j
@Component
public class ViewCountSyncTask {

    @Autowired
    private ViewCountCacheService viewCountCacheService;

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    @Scheduled(fixedRate = 5 * 60 * 1000)
    public void syncViewCounts() {
        Boolean locked = redisTemplate.opsForValue().setIfAbsent(RedisKeyConstant.VIEW_COUNT_SYNC_LOCK, "1", 30, TimeUnit.SECONDS);
        if (locked == null || !locked) {
            log.info("浏览量同步任务正在执行，跳过本次执行");
            return;
        }
        try {
            log.info("开始执行浏览量定时同步任务");
            viewCountCacheService.syncAllViewCounts();
            log.info("浏览量定时同步任务执行完成");
        } finally {
            redisTemplate.delete(RedisKeyConstant.VIEW_COUNT_SYNC_LOCK);
        }
    }
}
