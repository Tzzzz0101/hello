package com.lab.emp.ops.service;

import com.lab.emp.common.PageResult;
import com.lab.emp.ops.dto.LoginLogQueryDTO;
import com.lab.emp.ops.vo.OpsStatVO;
import com.lab.emp.ops.entity.SysLoginLog;

import java.util.List;

/**
 * 登录日志服务（模块③）：记录登录尝试、分页查询、趋势统计、失败次数风控。
 */
public interface LoginLogService {

    /** 记录一次登录尝试（成功或失败），写失败只记 warn，不影响登录主流程 */
    void record(SysLoginLog entry);

    PageResult<SysLoginLog> pageQuery(LoginLogQueryDTO query);

    /** 近 N 天登录趋势，缺失日期补 0 */
    List<OpsStatVO.LoginTrend> trend(int days);

    /** 距现在 minutes 分钟内该用户名的失败次数，用于锁定判断 */
    long countRecentFails(String username, int minutes);
}