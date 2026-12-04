package com.lab.emp.ops.common;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.support.SFunction;

import java.util.Map;

/**
 * 查询条件构造工具：分页归一化、LIKE 通配符转义、白名单排序。
 * <p>模块③的所有列表接口都只接受这里登记过的排序键，用户传什么都不会拼进 SQL，
 * 从而杜绝 order by 注入。</p>
 */
public final class QueryWrapperBuilder {

    public static final int DEFAULT_PAGE = 1;
    public static final int DEFAULT_SIZE = 10;
    public static final int MAX_SIZE = 100;

    private QueryWrapperBuilder() {
    }

    /** 页码小于 1 时回到第 1 页 */
    public static int page(Integer page) {
        return page == null || page < 1 ? DEFAULT_PAGE : page;
    }

    /** 每页条数：非法值取默认，超过上限按上限截断 */
    public static int size(Integer size) {
        if (size == null || size < 1) {
            return DEFAULT_SIZE;
        }
        return Math.min(size, MAX_SIZE);
    }

    public static boolean asc(String dir) {
        return "asc".equalsIgnoreCase(dir);
    }

    /**
     * 转义 LIKE 通配符，配合 MySQL 默认转义符 \ 使用。
     *
     * @return 可直接放进 "%" + escapeLike(kw) + "%" 的片段；空白关键词返回 null 表示不加条件
     */
    public static String escapeLike(String keyword) {
        if (keyword == null) {
            return null;
        }
        String trimmed = keyword.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        return trimmed.replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
    }

    /**
     * 白名单排序：key 命中则按该列排序，否则回落到 fallback 列。
     */
    public static <T> void applySort(LambdaQueryWrapper<T> wrapper,
                                     Map<String, SFunction<T, ?>> whitelist,
                                     String key,
                                     String dir,
                                     SFunction<T, ?> fallback) {
        SFunction<T, ?> column = key == null ? null : whitelist.get(key);
        if (column == null) {
            column = fallback;
        }
        wrapper.orderBy(true, asc(dir), column);
    }
}