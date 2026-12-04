package com.lab.emp.ops.controller;

import com.lab.emp.common.Result;
import com.lab.emp.aspect.RequirePerm;
import com.lab.emp.ops.service.OpsStatService;
import com.lab.emp.ops.vo.OpsStatVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 统计看板与系统监控接口（模块③）。
 */
@RestController
@RequestMapping("/ops")
public class StatController {

    private final OpsStatService opsStatService;

    public StatController(OpsStatService opsStatService) {
        this.opsStatService = opsStatService;
    }

    /** 看板：概览指标 + 状态分布 + 分类排行 + 发布/登录趋势 + 活跃用户 + 接口耗时 */
    @GetMapping("/stat/dashboard")
    @RequirePerm("ops:stat:view")
    public Result<OpsStatVO.Dashboard> dashboard(
            @RequestParam(defaultValue = "7") int days,
            @RequestParam(defaultValue = "5") int top) {
        return Result.success(opsStatService.dashboard(days, top));
    }

    /** 系统监控：JVM、数据库与日志表体量 */
    @GetMapping("/monitor")
    @RequirePerm("ops:monitor:view")
    public Result<OpsStatVO.Monitor> monitor() {
        return Result.success(opsStatService.monitor());
    }
}