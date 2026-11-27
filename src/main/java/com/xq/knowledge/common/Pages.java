package com.xq.knowledge.common;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

/** 分页参数整理 */
public final class Pages {

    private static final long DEFAULT_SIZE = 10;
    private static final long MAX_SIZE = 100;

    private Pages() {
    }

    /** page 从 1 开始；size 默认 10，最大 100 */
    public static <T> Page<T> of(Long page, Long size) {
        long current = page == null || page < 1 ? 1 : page;
        long pageSize = size == null || size < 1 ? DEFAULT_SIZE : Math.min(size, MAX_SIZE);
        return new Page<>(current, pageSize);
    }
}
