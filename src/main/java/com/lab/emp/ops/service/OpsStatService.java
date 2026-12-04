package com.lab.emp.ops.service;

import com.lab.emp.ops.vo.OpsStatVO;

/**
 * 统计与监控服务（模块③）：看板聚合、系统监控。
 */
public interface OpsStatService {

    /**
     * 统计看板：一次请求聚合全部图表数据。
     *
     * @param days  统计窗口（天），非法值回落 7，最大 90
     * @param topN  分类排行条数，非法值回落 5，最大 20
     */
    OpsStatVO.Dashboard dashboard(int days, int topN);

    /** 系统监控：JVM 指标、数据库连通性与日志表体量 */
    OpsStatVO.Monitor monitor();
}