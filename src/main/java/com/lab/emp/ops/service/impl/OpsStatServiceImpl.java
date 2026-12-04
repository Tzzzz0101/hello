package com.lab.emp.ops.service.impl;

import com.lab.emp.ops.mapper.OpsStatMapper;
import com.lab.emp.ops.service.LoginLogService;
import com.lab.emp.ops.service.OpsStatService;
import com.lab.emp.ops.vo.OpsStatVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import javax.sql.DataSource;
import java.lang.management.ManagementFactory;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 统计看板实现。
 * <p>聚合尽量在一次往返内完成（overview 九个子查询、趋势图条件聚合），
 * 缺失的日期在内存里补 0，避免前端画图断轴。</p>
 */
@Service
public class OpsStatServiceImpl implements OpsStatService {

    private static final Logger log = LoggerFactory.getLogger(OpsStatServiceImpl.class);
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /** 状态展示顺序与中文名，与统计 SQL 的 FIELD(...) 保持一致 */
    private static final String[][] STATUS_TEXT = {
            {"DRAFT", "草稿"}, {"PENDING", "待审核"}, {"PUBLISHED", "已发布"},
            {"REJECTED", "已驳回"}, {"OFFLINE", "已下架"}
    };

    private final OpsStatMapper opsStatMapper;
    private final LoginLogService loginLogService;
    private final JdbcTemplate jdbcTemplate;

    public OpsStatServiceImpl(OpsStatMapper opsStatMapper,
                              LoginLogService loginLogService,
                              DataSource dataSource) {
        this.opsStatMapper = opsStatMapper;
        this.loginLogService = loginLogService;
        this.jdbcTemplate = new JdbcTemplate(dataSource);
    }

    @Override
    public OpsStatVO.Dashboard dashboard(int days, int topN) {
        int span = days <= 0 ? 7 : Math.min(days, 90);
        int limit = topN <= 0 ? 5 : Math.min(topN, 20);

        OpsStatVO.Dashboard dashboard = new OpsStatVO.Dashboard();
        dashboard.setDays(span);
        dashboard.setGeneratedAt(LocalDateTime.now().format(TS));
        dashboard.setOverview(opsStatMapper.overview());
        dashboard.setStatusDistribution(fillStatus(opsStatMapper.statusDistribution()));
        dashboard.setTopCategories(opsStatMapper.topCategories(limit));
        dashboard.setPublishTrend(fillPublishTrend(opsStatMapper.publishTrend(span), span));
        dashboard.setLoginTrend(loginLogService.trend(span));
        dashboard.setActiveUsers(opsStatMapper.activeUsers(span, 10));
        dashboard.setApiCost(opsStatMapper.apiCost(span));
        dashboard.setModuleCount(opsStatMapper.moduleCount(span));
        return dashboard;
    }

    /** 没有文章的状态也要出现在图例里，值为 0 */
    private List<OpsStatVO.StatusCount> fillStatus(List<OpsStatVO.StatusCount> rows) {
        Map<String, OpsStatVO.StatusCount> found = new LinkedHashMap<>();
        if (rows != null) {
            for (OpsStatVO.StatusCount row : rows) {
                found.put(row.getStatus(), row);
            }
        }
        List<OpsStatVO.StatusCount> result = new ArrayList<>();
        for (String[] pair : STATUS_TEXT) {
            OpsStatVO.StatusCount row = found.get(pair[0]);
            if (row == null) {
                row = new OpsStatVO.StatusCount();
                row.setStatus(pair[0]);
                row.setStatusText(pair[1]);
            }
            result.add(row);
        }
        return result;
    }

    private List<OpsStatVO.TrendPoint> fillPublishTrend(List<OpsStatVO.TrendPoint> rows, int days) {
        Map<String, OpsStatVO.TrendPoint> byDay = new LinkedHashMap<>();
        if (rows != null) {
            for (OpsStatVO.TrendPoint row : rows) {
                byDay.put(row.getDate(), row);
            }
        }
        List<OpsStatVO.TrendPoint> result = new ArrayList<>();
        LocalDate today = LocalDate.now();
        for (int i = days - 1; i >= 0; i--) {
            String day = today.minusDays(i).format(DAY);
            OpsStatVO.TrendPoint row = byDay.get(day);
            if (row == null) {
                row = new OpsStatVO.TrendPoint();
                row.setDate(day);
            }
            result.add(row);
        }
        return result;
    }

    @Override
    public OpsStatVO.Monitor monitor() {
        OpsStatVO.Monitor monitor = new OpsStatVO.Monitor();
        monitor.setJavaVersion(System.getProperty("java.version"));
        monitor.setOsName(System.getProperty("os.name"));
        monitor.setUptimeSeconds(ManagementFactory.getRuntimeMXBean().getUptime() / 1000);
        monitor.setThreadCount(ManagementFactory.getThreadMXBean().getThreadCount());

        Runtime runtime = Runtime.getRuntime();
        long used = (runtime.totalMemory() - runtime.freeMemory()) / (1024 * 1024);
        monitor.setHeapUsedMb(used);
        monitor.setHeapMaxMb(runtime.maxMemory() / (1024 * 1024));

        List<String> notes = new ArrayList<>();
        long started = System.nanoTime();
        try {
            jdbcTemplate.queryForObject("SELECT 1", Integer.class);
            monitor.setDbOk(true);
        } catch (RuntimeException e) {
            monitor.setDbOk(false);
            notes.add("数据库连通性检查失败：" + e.getMessage());
            log.warn("系统监控：数据库连通性检查失败", e);
        }
        monitor.setDbLatencyMs((System.nanoTime() - started) / 1_000_000);

        try {
            Long operRows = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM sys_log", Long.class);
            Long loginRows = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM sys_login_log", Long.class);
            monitor.setLogTableRows(operRows == null ? 0L : operRows);
            monitor.setLoginLogTableRows(loginRows == null ? 0L : loginRows);
        } catch (RuntimeException e) {
            notes.add("日志表体量统计失败：" + e.getMessage());
        }

        if (!notes.isEmpty()) {
            monitor.setNotes(notes);
        }
        return monitor;
    }
}