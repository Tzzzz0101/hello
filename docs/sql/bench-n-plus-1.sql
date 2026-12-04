USE ssm_emp;
DROP PROCEDURE IF EXISTS bench_n1;
DELIMITER $$
CREATE PROCEDURE bench_n1(IN n INT)
BEGIN
    DECLARE i INT DEFAULT 0;
    DECLARE c INT DEFAULT 0;
    WHILE i < n DO
        SELECT COUNT(*) INTO c FROM cms_category WHERE category_id = 1 + (i % 8);
        SET i = i + 1;
    END WHILE;
END$$
DELIMITER ;

SELECT '=== N+1 形态：200 次单行查询' AS step;
SET @t1 = NOW(6);
CALL bench_n1(200);
SELECT TIMESTAMPDIFF(MICROSECOND, @t1, NOW(6)) AS micros_n_plus_1;

SELECT '=== 批量形态：1 次 IN 查询（200 个 id）' AS step;
SET @t2 = NOW(6);
SELECT COUNT(*) INTO @c FROM cms_category
WHERE category_id IN (1,2,3,4,5,6,7,8,1,2,3,4,5,6,7,8,1,2,3,4,5,6,7,8,1,2,3,4,5,6,7,8,1,2,3,4,5,6,7,8,1,2,3,4,5,6,7,8,1,2,3,4,5,6,7,8,1,2,3,4,5,6,7,8,1,2,3,4,5,6,7,8,1,2,3,4,5,6,7,8,1,2,3,4,5,6,7,8,1,2,3,4,5,6,7,8,1,2,3,4,5,6,7,8,1,2,3,4,5,6,7,8,1,2,3,4,5,6,7,8,1,2,3,4,5,6,7,8,1,2,3,4,5,6,7,8,1,2,3,4,5,6,7,8,1,2,3,4,5,6,7,8,1,2,3,4,5,6,7,8,1,2,3,4,5,6,7,8,1,2,3,4,5,6,7,8,1,2,3,4,5,6,7,8,1,2,3,4,5,6,7,8);
SELECT TIMESTAMPDIFF(MICROSECOND, @t2, NOW(6)) AS micros_batch;

SELECT '=== 清理压测数据' AS step;
DELETE FROM sys_log WHERE params REGEXP '^\\{"id":[0-9]+\\}$';
DROP PROCEDURE IF EXISTS bench_n1;
SELECT COUNT(*) AS sys_log_rows_after FROM sys_log;