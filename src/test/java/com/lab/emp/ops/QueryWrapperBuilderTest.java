package com.lab.emp.ops;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.support.SFunction;
import com.lab.emp.ops.common.QueryWrapperBuilder;
import com.lab.emp.ops.entity.SysLoginLog;
import org.junit.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * 模块③ 通用查询规范单元测试：分页归一化、LIKE 转义、排序白名单。
 * 不依赖 Spring 容器与数据库，毫秒级执行。
 */
public class QueryWrapperBuilderTest {

    @Test
    public void pageNormalized() {
        assertEquals(1, QueryWrapperBuilder.page(null));
        assertEquals(1, QueryWrapperBuilder.page(0));
        assertEquals(1, QueryWrapperBuilder.page(-3));
        assertEquals(7, QueryWrapperBuilder.page(7));
    }

    @Test
    public void sizeNormalized() {
        assertEquals(10, QueryWrapperBuilder.size(null));
        assertEquals(10, QueryWrapperBuilder.size(0));
        assertEquals(10, QueryWrapperBuilder.size(-1));
        assertEquals(20, QueryWrapperBuilder.size(20));
        assertEquals(100, QueryWrapperBuilder.size(5000));
    }

    @Test
    public void dirParsed() {
        assertTrue(QueryWrapperBuilder.asc("asc"));
        assertTrue(QueryWrapperBuilder.asc("ASC"));
        assertFalse(QueryWrapperBuilder.asc("desc"));
        assertFalse(QueryWrapperBuilder.asc(null));
    }

    @Test
    public void likeWildcardEscaped() {
        assertNull(QueryWrapperBuilder.escapeLike(null));
        assertNull(QueryWrapperBuilder.escapeLike("   "));
        assertEquals("abc", QueryWrapperBuilder.escapeLike("  abc "));
        assertEquals("100\\%", QueryWrapperBuilder.escapeLike("100%"));
        assertEquals("a\\_b", QueryWrapperBuilder.escapeLike("a_b"));
        assertEquals("a\\\\b", QueryWrapperBuilder.escapeLike("a\\b"));
    }

    @Test
    public void sortFallsBackWhenKeyNotInWhitelist() {
        Map<String, SFunction<SysLoginLog, ?>> whitelist = new HashMap<>();
        whitelist.put("loginTime", SysLoginLog::getLoginTime);

        LambdaQueryWrapper<SysLoginLog> ok = new LambdaQueryWrapper<>();
        QueryWrapperBuilder.applySort(ok, whitelist, "loginTime", "asc", SysLoginLog::getLoginId);
        String okSql = ok.getSqlSegment();
        assertTrue("命中白名单应按 login_time 排序", okSql.contains("login_time"));
        assertTrue("asc 应生成 ASC", okSql.contains("ASC"));

        LambdaQueryWrapper<SysLoginLog> bad = new LambdaQueryWrapper<>();
        // 典型注入尝试：不在白名单里，必须回落到 login_id
        QueryWrapperBuilder.applySort(bad, whitelist, "id; drop table sys_login_log", "desc", SysLoginLog::getLoginId);
        String badSql = bad.getSqlSegment();
        assertTrue("非法键应回落到 login_id", badSql.contains("login_id"));
        assertFalse("不得把用户输入拼进 SQL", badSql.toLowerCase().contains("drop"));
    }
}