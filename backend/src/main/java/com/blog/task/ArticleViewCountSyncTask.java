package com.blog.task;

import com.blog.service.ArticleViewCountService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class ArticleViewCountSyncTask {

    private static final Logger log = LoggerFactory.getLogger(ArticleViewCountSyncTask.class);

    @Autowired
    private ArticleViewCountService articleViewCountService;

    @Scheduled(fixedRate = 5 * 60 * 1000)
    public void syncViewCountToDB() {
        log.info("开始定时同步文章浏览量到数据库...");
        try {
            articleViewCountService.syncAllToDB();
        } catch (Exception e) {
            log.error("定时同步文章浏览量异常", e);
        }
    }
}
