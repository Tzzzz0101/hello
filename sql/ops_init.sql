-- ===========================================================================
-- 模块③ 运维与统计：登录日志表 + 操作日志补列 + 索引 + 权限种子
-- 前置：已执行 cms_init.sql（库 ssm_emp 中存在 sys_log / sys_permission 等表）
-- 执行：mysql -u root -p < sql/ops_init.sql
-- 说明：脚本可重复执行（表用 IF NOT EXISTS，列用存储过程检测）
-- ===========================================================================
USE ssm_emp;

-- ---------------------------------------------------------------------------
-- 1. 登录日志：每一次登录尝试都留痕，成功与失败分开记，失败原因可审计
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS sys_login_log (
    login_id    BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    user_id     INT          DEFAULT NULL COMMENT '命中用户时记录，账号不存在则为空',
    username    VARCHAR(32)  NOT NULL COMMENT '登录名（原样记录，便于排查撞库）',
    ip          VARCHAR(45)  DEFAULT NULL COMMENT '来源 IP，兼容 IPv6',
    user_agent  VARCHAR(255) DEFAULT NULL COMMENT '浏览器 UA，前端展示时截断',
    success     TINYINT      NOT NULL DEFAULT 1 COMMENT '1 成功 / 0 失败',
    fail_reason VARCHAR(120) DEFAULT NULL COMMENT '失败原因：口令错误 / 账号禁用 / 锁定中',
    login_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '登录时间',
    PRIMARY KEY (login_id),
    KEY idx_login_username_time (username, login_time),
    KEY idx_login_time (login_time),
    KEY idx_login_success (success, login_time)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT '登录日志';

-- ---------------------------------------------------------------------------
-- 2. sys_log 补列：接口路径与业务结果码（原表只有 method 与 status）
-- ---------------------------------------------------------------------------
DROP PROCEDURE IF EXISTS add_column_if_missing;
DELIMITER $$
CREATE PROCEDURE add_column_if_missing(IN tbl VARCHAR(64), IN col VARCHAR(64), IN ddl VARCHAR(255))
BEGIN
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns
                   WHERE table_schema = DATABASE() AND table_name = tbl AND column_name = col) THEN
        SET @ddl = CONCAT('ALTER TABLE ', tbl, ' ADD COLUMN ', ddl);
        PREPARE stmt FROM @ddl;
        EXECUTE stmt;
        DEALLOCATE PREPARE stmt;
    END IF;
END$$
DELIMITER ;

CALL add_column_if_missing('sys_log', 'request_uri', 'request_uri VARCHAR(160) DEFAULT NULL COMMENT ''请求路径'' AFTER method');
CALL add_column_if_missing('sys_log', 'result_code', 'result_code INT DEFAULT NULL COMMENT ''业务结果码，200/400/403/500'' AFTER status');

DROP PROCEDURE IF EXISTS add_column_if_missing;

-- 索引：按模块筛、按耗时倒序、按状态+时间筛，三个都是日志页的真实查询模式
DROP PROCEDURE IF EXISTS add_index_if_missing;
DELIMITER $$
CREATE PROCEDURE add_index_if_missing(IN tbl VARCHAR(64), IN idx VARCHAR(64), IN cols VARCHAR(255))
BEGIN
    IF NOT EXISTS (SELECT 1 FROM information_schema.statistics
                   WHERE table_schema = DATABASE() AND table_name = tbl AND index_name = idx) THEN
        SET @ddl = CONCAT('ALTER TABLE ', tbl, ' ADD INDEX ', idx, ' (', cols, ')');
        PREPARE stmt FROM @ddl;
        EXECUTE stmt;
        DEALLOCATE PREPARE stmt;
    END IF;
END$$
DELIMITER ;

CALL add_index_if_missing('sys_log', 'idx_log_module_time', 'module, create_time');
CALL add_index_if_missing('sys_log', 'idx_log_cost', 'cost_ms');
CALL add_index_if_missing('sys_log', 'idx_log_status_time', 'status, create_time');
-- 覆盖索引：活跃用户统计按时间过滤、按 user_id/username 分组，避免回表
CALL add_index_if_missing('sys_log', 'idx_log_time_user', 'create_time, user_id, username');

DROP PROCEDURE IF EXISTS add_index_if_missing;

-- ---------------------------------------------------------------------------
-- 3. 权限种子：日志审计、登录日志、统计看板、系统监控
-- ---------------------------------------------------------------------------
INSERT INTO sys_permission (perm_code, perm_name, perm_type, parent_id, path, sort)
SELECT 'ops:log:list', '操作日志审计', 'MENU', 0, '/ops-logs', 17
WHERE NOT EXISTS (SELECT 1 FROM sys_permission WHERE perm_code = 'ops:log:list');

INSERT INTO sys_permission (perm_code, perm_name, perm_type, parent_id, path, sort)
SELECT 'ops:log:export', '日志导出', 'API',
       (SELECT perm_id FROM (SELECT perm_id FROM sys_permission WHERE perm_code = 'ops:log:list') t), NULL, 18
WHERE NOT EXISTS (SELECT 1 FROM sys_permission WHERE perm_code = 'ops:log:export');

INSERT INTO sys_permission (perm_code, perm_name, perm_type, parent_id, path, sort)
SELECT 'ops:login:list', '登录日志', 'MENU', 0, '/ops-logins', 19
WHERE NOT EXISTS (SELECT 1 FROM sys_permission WHERE perm_code = 'ops:login:list');

INSERT INTO sys_permission (perm_code, perm_name, perm_type, parent_id, path, sort)
SELECT 'ops:stat:view', '统计看板', 'MENU', 0, '/ops-stat', 20
WHERE NOT EXISTS (SELECT 1 FROM sys_permission WHERE perm_code = 'ops:stat:view');

INSERT INTO sys_permission (perm_code, perm_name, perm_type, parent_id, path, sort)
SELECT 'ops:monitor:view', '系统监控', 'MENU', 0, '/ops-monitor', 21
WHERE NOT EXISTS (SELECT 1 FROM sys_permission WHERE perm_code = 'ops:monitor:view');

-- 管理员拿全部新权限
INSERT INTO sys_role_permission (role_id, perm_id)
SELECT r.role_id, p.perm_id
FROM sys_role r CROSS JOIN sys_permission p
WHERE r.role_code = 'ADMIN'
  AND p.perm_code IN ('ops:log:list', 'ops:log:export', 'ops:login:list', 'ops:stat:view', 'ops:monitor:view')
  AND NOT EXISTS (SELECT 1 FROM sys_role_permission rp
                  WHERE rp.role_id = r.role_id AND rp.perm_id = p.perm_id);

-- 审核员看日志与登录日志（审计职责），不给导出与监控
INSERT INTO sys_role_permission (role_id, perm_id)
SELECT r.role_id, p.perm_id
FROM sys_role r CROSS JOIN sys_permission p
WHERE r.role_code = 'AUDITOR'
  AND p.perm_code IN ('ops:log:list', 'ops:login:list', 'ops:stat:view')
  AND NOT EXISTS (SELECT 1 FROM sys_role_permission rp
                  WHERE rp.role_id = r.role_id AND rp.perm_id = p.perm_id);

-- ---------------------------------------------------------------------------
-- 4. 校验
-- ---------------------------------------------------------------------------
SELECT 'sys_login_log' AS tbl, COUNT(*) AS cnt FROM sys_login_log
UNION ALL SELECT 'sys_log', COUNT(*) FROM sys_log
UNION ALL SELECT 'sys_permission', COUNT(*) FROM sys_permission;

SHOW INDEX FROM sys_log;
SHOW INDEX FROM sys_login_log;