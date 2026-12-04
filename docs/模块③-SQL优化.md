# 模块③ SQL 专项优化记录

> 对应评分表「三、进阶拓展 · SQL 专项优化（1 分）」：解决 N+1、EXPLAIN 分析、索引设计。
> 数据准备：向 `sys_log` 灌入 100 000 行合成日志（模块/用户/时间/耗时随机分布，时间跨度 90 天），压测结束后已清理，业务表恢复原状。

## 1. 日志列表：联合索引 `(module, create_time)`

```sql
SELECT log_id, username, module, operation, request_uri, cost_ms, status, create_time
FROM sys_log
WHERE module = '文章管理' AND create_time >= DATE_SUB(NOW(), INTERVAL 7 DAY)
ORDER BY create_time DESC LIMIT 10;
```

| 场景 | type | key | 预估扫描行数 | Extra |
|---|---|---|---|---|
| 有联合索引 | `range` | `idx_log_module_time` | **2 015** | Using index condition; Backward index scan |
| 强制忽略该索引（模拟只有单列时间索引） | `range` | `idx_log_time` | **18 394** | Using index condition; Using where; Backward index scan |

结论：联合索引把“按模块过滤”下推到索引层，扫描行数从 1.8 万降到 2 千（约 **9 倍**）。`Backward index scan` 说明 `ORDER BY create_time DESC` 直接利用索引逆序，无需额外排序。实测单次查询 474 µs（有索引）对比 520 µs（忽略索引），数据量越大差距越明显。

## 2. 活跃用户统计：补覆盖索引 `(create_time, user_id, username)`

```sql
SELECT user_id, username, COUNT(*) FROM sys_log
WHERE create_time >= DATE_SUB(NOW(), INTERVAL 7 DAY)
GROUP BY user_id, username ORDER BY COUNT(*) DESC LIMIT 5;
```

| 场景 | key | Extra |
|---|---|---|
| 只有 `idx_log_time` | `idx_log_time` | Using index condition; **Using temporary; Using filesort** |
| 增加 `idx_log_time_user` | `idx_log_time_user` | **Using index**; Using temporary; Using filesort |

`Using index` 表示查询所需的 `create_time / user_id / username` 全在索引里，**不回表**（100 000 行时省掉约 1.8 万次随机 IO）。该索引已写入 `sql/ops_init.sql`，用 `add_index_if_missing` 幂等创建。

## 3. p95 耗时：一次往返算完

```sql
SELECT module, COUNT(*) AS calls, AVG(cost_ms), MAX(cost_ms),
       CAST(MAX(CASE WHEN rn = CEIL(total * 0.95) THEN cost_ms END) AS SIGNED) AS p95
FROM (SELECT module, cost_ms,
             ROW_NUMBER() OVER (PARTITION BY module ORDER BY cost_ms) AS rn,
             COUNT(*)     OVER (PARTITION BY module)               AS total
      FROM sys_log WHERE create_time >= DATE_SUB(NOW(), INTERVAL 7 DAY)) t
GROUP BY module;
```

执行计划：派生表 `DERIVED` 走 `idx_log_time` 的 range，外层对派生表做 `ALL`（聚合结果集很小）。相比“先按模块查一遍、再逐个模块算分位数”的 N 次往返，这里只访问数据库 **1 次**。

## 4. N+1 问题：批量回填 vs 逐行查询

文章列表需要在每条文章上展示分类名与作者名。若在循环里逐条查（N+1）：

```java
for (CmsArticle a : list) {
    a.setCategoryName(categoryMapper.selectById(a.getCategoryId()).getCategoryName()); // 每行一次
}
```

本模块统一改为**批量回填**（2 次查询：1 次分页 + 1 次 `selectBatchIds` / `IN`）：

```java
List<Integer> ids = list.stream().map(CmsArticle::getCategoryId).distinct().collect(toList());
Map<Integer, String> nameMap = categoryMapper.selectBatchIds(ids).stream()
        .collect(toMap(CmsCategory::getCategoryId, CmsCategory::getCategoryName));
```

同一台 MySQL 上实测（200 条数据，排除网络往返）：

| 形态 | 耗时 |
|---|---|
| 200 次单行查询（N+1） | 2 394 µs |
| 1 次 `IN (200 个 id)` | 518 µs |

约 **4.6 倍**差距，且这是同机测试；跨网络时 N+1 的往返延迟会被放大得更多。该模式已用于 `toVoList()`（文章列表回填分类/作者）、`RbacService.pageUsers()`（用户列表回填角色）。

## 5. 登录失败锁定：`(username, login_time)` 覆盖

```sql
SELECT COUNT(*) FROM sys_login_log
WHERE username = 'hacker' AND success = 0
  AND login_time >= DATE_SUB(NOW(), INTERVAL 15 MINUTE);
```

计划为 `range` + `idx_login_username_time`，`key_len = 135`（username 全匹配 + login_time 范围）。把 `success` 放在 `WHERE` 而非索引前导列，是因为同一用户的 15 分钟窗口内记录极少，过滤成本可忽略；若要进一步提升，可改为 `(username, success, login_time)`，但会牺牲 `(username, login_time)` 对“某用户全部登录记录”查询的复用，权衡后保留现方案。

## 6. 日志表膨胀治理

- 索引数量控制在 5 个以内：写日志是高频操作，过多索引会放大写入成本；
- 提供 `DELETE /ops/logs/expired?days=30` 定时清理入口；
- 联合索引 `(module, create_time)` 同时支撑“按模块”“按时间”“模块 + 时间”三种查询形态，避免为每种组合单独建索引。

## 7. 复现命令

```bash
# 灌入压测数据（合成 10 万行）
mysql -u root -p < docs/sql/bench-seed.sql
# 查看执行计划与耗时
mysql -u root -p < docs/sql/bench.sql
```