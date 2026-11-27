package com.xq.knowledge.common;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import java.util.List;
import java.util.function.Function;

/**
 * 统一分页结果。
 * page/size/total 用 int：全局 Long→字符串序列化会让前端 el-pagination 当成缺省直接不渲染。
 */
public record PageResult<T>(
        List<T> records,
        int total,
        int page,
        int size
) {

    /** 从 MyBatis-Plus 分页结果转换 */
    public static <E, T> PageResult<T> of(Page<E> page, Function<E, T> mapper) {
        return new PageResult<>(
                page.getRecords().stream().map(mapper).toList(),
                (int) page.getTotal(),
                (int) page.getCurrent(),
                (int) page.getSize());
    }

    /** 已是目标类型的分页结果 */
    public static <T> PageResult<T> of(Page<T> page) {
        return new PageResult<>(
                page.getRecords(),
                (int) page.getTotal(),
                (int) page.getCurrent(),
                (int) page.getSize());
    }
}
