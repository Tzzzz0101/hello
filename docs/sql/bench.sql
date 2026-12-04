USE ssm_emp;
SELECT '=== 数据量' AS step;
SELECT COUNT(*) AS sys_log_rows FROM sys_log;

SELECT '=== A1 走联合索引 (module, create_time)' AS step;
EXPLAIN SELECT log_id, username, module, operation, request_uri, cost_ms, status, create_time
FROM sys_log
WHERE module = '文章管理' AND create_time >= DATE_SUB(NOW(), INTERVAL 7 DAY)
ORDER BY create_time DESC LIMIT 10;

SELECT '=== A2 强制忽略索引（模拟无联合索引）' AS step;
EXPLAIN SELECT log_id, username, module, operation, request_uri, cost_ms, status, create_time
FROM sys_log IGNORE INDEX (idx_log_module_time)
WHERE module = '文章管理' AND create_time >= DATE_SUB(NOW(), INTERVAL 7 DAY)
ORDER BY create_time DESC LIMIT 10;

SELECT '=== B1 计时：走索引' AS step;
SET @t1 = NOW(6);
SELECT COUNT(*) INTO @c1 FROM (
  SELECT log_id FROM sys_log
  WHERE module = '文章管理' AND create_time >= DATE_SUB(NOW(), INTERVAL 7 DAY)
  ORDER BY create_time DESC LIMIT 10) t;
SELECT TIMESTAMPDIFF(MICROSECOND, @t1, NOW(6)) AS micros_index;

SELECT '=== B2 计时：忽略索引' AS step;
SET @t2 = NOW(6);
SELECT COUNT(*) INTO @c2 FROM (
  SELECT log_id FROM sys_log IGNORE INDEX (idx_log_module_time)
  WHERE module = '文章管理' AND create_time >= DATE_SUB(NOW(), INTERVAL 7 DAY)
  ORDER BY create_time DESC LIMIT 10) t;
SELECT TIMESTAMPDIFF(MICROSECOND, @t2, NOW(6)) AS micros_no_index;

SELECT '=== C1 活跃用户统计：当前写法' AS step;
EXPLAIN SELECT user_id, username, COUNT(*) AS cnt FROM sys_log
WHERE create_time >= DATE_SUB(NOW(), INTERVAL 7 DAY)
GROUP BY user_id, username ORDER BY cnt DESC LIMIT 5;

SELECT '=== C2 活跃用户统计：覆盖索引版本' AS step;
EXPLAIN SELECT user_id, username, COUNT(*) AS cnt FROM sys_log FORCE INDEX (idx_log_time)
WHERE create_time >= DATE_SUB(NOW(), INTERVAL 7 DAY)
GROUP BY user_id, username ORDER BY cnt DESC LIMIT 5;

SELECT '=== D 失败锁定计数' AS step;
EXPLAIN SELECT COUNT(*) FROM sys_login_log
WHERE username = 'hacker' AND success = 0 AND login_time >= DATE_SUB(NOW(), INTERVAL 15 MINUTE);