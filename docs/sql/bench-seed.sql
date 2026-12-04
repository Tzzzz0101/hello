USE ssm_emp;
SET SESSION cte_max_recursion_depth = 200000;
INSERT INTO sys_log (user_id, username, module, operation, method, request_uri, params, ip, cost_ms, result_code, status, create_time)
WITH RECURSIVE seq AS (SELECT 1 AS n UNION ALL SELECT n + 1 FROM seq WHERE n < 100000)
SELECT 1 + (n % 3),
       ELT(1 + (n % 3), 'admin', 'editor', 'auditor'),
       ELT(1 + (n % 5), '文章管理', '分类管理', '用户管理', '日志管理', '统计看板'),
       ELT(1 + (n % 4), '新增', '修改', '发布', '审核'),
       'com.lab.emp.controller.XxxController.yyy',
       ELT(1 + (n % 5), '/emp-mis/articles', '/emp-mis/categories', '/emp-mis/users', '/emp-mis/ops/logs', '/emp-mis/ops/stat/dashboard'),
       CONCAT('{"id":', n, '}'),
       '127.0.0.1',
       (n * 37) % 800,
       200,
       IF(n % 23 = 0, 0, 1),
       NOW() - INTERVAL (n % 129600) MINUTE
FROM seq;
SELECT COUNT(*) AS total_rows FROM sys_log;