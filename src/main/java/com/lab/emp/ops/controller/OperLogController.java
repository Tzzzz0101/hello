package com.lab.emp.ops.controller;

import com.lab.emp.common.PageResult;
import com.lab.emp.common.Result;
import com.lab.emp.entity.SysLog;
import com.lab.emp.aspect.OpLog;
import com.lab.emp.aspect.RequirePerm;
import com.lab.emp.ops.dto.LoginLogQueryDTO;
import com.lab.emp.ops.dto.OperLogQueryDTO;
import com.lab.emp.ops.entity.SysLoginLog;
import com.lab.emp.ops.service.LoginLogService;
import com.lab.emp.ops.service.OperLogService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 运维日志接口（模块③）：操作日志查询/详情/导出/清理，登录日志查询。
 */
@RestController
@RequestMapping("/ops")
public class OperLogController {

    private static final Logger log = LoggerFactory.getLogger(OperLogController.class);
    private static final DateTimeFormatter FILE_TS = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final OperLogService operLogService;
    private final LoginLogService loginLogService;

    public OperLogController(OperLogService operLogService, LoginLogService loginLogService) {
        this.operLogService = operLogService;
        this.loginLogService = loginLogService;
    }

    /** 操作日志列表：模块/操作人/URI/关键词/结果/最小耗时/时间范围 + 排序 */
    @GetMapping("/logs")
    @RequirePerm("ops:log:list")
    public Result<PageResult<SysLog>> list(OperLogQueryDTO query) {
        return Result.success(operLogService.pageQuery(query));
    }

    @GetMapping("/logs/{logId}")
    @RequirePerm("ops:log:list")
    public Result<SysLog> detail(@PathVariable Long logId) {
        return Result.success(operLogService.detail(logId));
    }

    /** 按当前筛选条件导出 CSV（带 BOM，Excel 直接打开不乱码） */
    @GetMapping("/logs/export")
    @RequirePerm("ops:log:export")
    @OpLog(module = "运维", operation = "导出操作日志")
    public void export(OperLogQueryDTO query, HttpServletResponse response) throws IOException {
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType("text/csv;charset=UTF-8");
        String filename = "oper-log-" + LocalDateTime.now().format(FILE_TS) + ".csv";
        response.setHeader("Content-Disposition",
                "attachment; filename=\"oper-log.csv\"; filename*=UTF-8''"
                        + URLEncoder.encode(filename, StandardCharsets.UTF_8.name()));

        PrintWriter writer = response.getWriter();
        writer.write('\uFEFF');
        int rows = operLogService.exportCsv(query, writer);
        log.info("导出操作日志：{} 条，筛选条件 module={}, username={}",
                rows, query.getModule(), query.getUsername());
    }

    /** 批量清理：按 id 列表删除 */
    @DeleteMapping("/logs")
    @RequirePerm("ops:log:export")
    @OpLog(module = "运维", operation = "批量清理操作日志")
    public Result<Integer> cleanup(@RequestBody(required = false) List<Long> logIds) {
        return Result.success(operLogService.deleteByIds(logIds));
    }

    /** 按保留天数清理：?days=30 表示删除 30 天之前的日志 */
    @DeleteMapping("/logs/expired")
    @RequirePerm("ops:log:export")
    @OpLog(module = "运维", operation = "清理过期操作日志")
    public Result<Integer> cleanupExpired(@RequestParam(defaultValue = "30") int days) {
        return Result.success(operLogService.deleteBefore(days));
    }

    @GetMapping("/login-logs")
    @RequirePerm("ops:login:list")
    public Result<PageResult<SysLoginLog>> loginLogs(LoginLogQueryDTO query) {
        return Result.success(loginLogService.pageQuery(query));
    }
}