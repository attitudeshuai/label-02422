package com.blog.constant;

public class RedisKeyConstant {
    public static final String ARTICLE_VIEW_COUNT_HASH = "article:view:counts";
    public static final int VIEW_COUNT_SYNC_THRESHOLD = 100;
    public static final String VIEW_COUNT_SYNC_LOCK = "article:view:count:sync:lock";
}
