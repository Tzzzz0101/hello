USE ssm_emp;
SELECT '=== 加覆盖索引前' AS step;
EXPLAIN SELECT user_id, username, COUNT(*) AS cnt FROM sys_log
WHERE create_time >= DATE_SUB(NOW(), INTERVAL 7 DAY)
GROUP BY user_id, username ORDER BY cnt DESC LIMIT 5;

ALTER TABLE sys_log ADD INDEX idx_log_time_user (create_time, user_id, username);

SELECT '=== 加覆盖索引后' AS step;
EXPLAIN SELECT user_id, username, COUNT(*) AS cnt FROM sys_log
WHERE create_time >= DATE_SUB(NOW(), INTERVAL 7 DAY)
GROUP BY user_id, username ORDER BY cnt DESC LIMIT 5;

SELECT '=== 计时对比（活跃用户）' AS step;
SET @t1 = NOW(6);
SELECT COUNT(*) INTO @x FROM (SELECT user_id FROM sys_log WHERE create_time >= DATE_SUB(NOW(), INTERVAL 7 DAY)
  GROUP BY user_id, username) t;
SELECT TIMESTAMPDIFF(MICROSECOND, @t1, NOW(6)) AS micros_covering;

SELECT '=== p95 查询计划' AS step;
EXPLAIN SELECT module, calls, avg_cost, max_cost, p95_cost FROM (
  SELECT module, COUNT(*) AS calls, AVG(cost_ms) AS avg_cost, MAX(cost_ms) AS max_cost,
         CAST(MAX(CASE WHEN rn = CEIL(total * 0.95) THEN cost_ms END) AS SIGNED) AS p95_cost
  FROM (SELECT module, cost_ms,
               ROW_NUMBER() OVER (PARTITION BY module ORDER BY cost_ms) AS rn,
               COUNT(*) OVER (PARTITION BY module) AS total
        FROM sys_log WHERE create_time >= DATE_SUB(NOW(), INTERVAL 7 DAY)) t
  GROUP BY module) g;