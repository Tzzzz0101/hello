package com.lab.emp.ops.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.support.SFunction;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lab.emp.common.PageResult;
import com.lab.emp.ops.common.QueryWrapperBuilder;
import com.lab.emp.ops.dto.LoginLogQueryDTO;
import com.lab.emp.ops.entity.SysLoginLog;
import com.lab.emp.ops.mapper.OpsStatMapper;
import com.lab.emp.ops.mapper.SysLoginLogMapper;
import com.lab.emp.ops.service.LoginLogService;
import com.lab.emp.ops.vo.OpsStatVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 登录日志实现。
 * <p>登录成败都要留痕：失败原因单独落一列，便于事后区分"口令错"与"账号禁用"。</p>
 */
@Service
public class LoginLogServiceImpl implements LoginLogService {

    private static final Logger log = LoggerFactory.getLogger(LoginLogServiceImpl.class);
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private static final Map<String, SFunction<SysLoginLog, ?>> SORTS = new LinkedHashMap<>();

    static {
        SORTS.put("loginTime", SysLoginLog::getLoginTime);
        SORTS.put("loginId", SysLoginLog::getLoginId);
    }

    private final SysLoginLogMapper loginLogMapper;
    private final OpsStatMapper opsStatMapper;

    public LoginLogServiceImpl(SysLoginLogMapper loginLogMapper, OpsStatMapper opsStatMapper) {
        this.loginLogMapper = loginLogMapper;
        this.opsStatMapper = opsStatMapper;
    }

    @Override
    public void record(SysLoginLog entry) {
        try {
            loginLogMapper.insert(entry);
        } catch (RuntimeException e) {
            log.warn("登录日志落库失败（已忽略）：username={}, err={}",
                    entry.getUsername(), e.getMessage());
        }
    }

    @Override
    public PageResult<SysLoginLog> pageQuery(LoginLogQueryDTO query) {
        LambdaQueryWrapper<SysLoginLog> wrapper = new LambdaQueryWrapper<>();
        if (query.getUsername() != null && !query.getUsername().trim().isEmpty()) {
            wrapper.like(SysLoginLog::getUsername, query.getUsername().trim());
        }
        if (query.getIp() != null && !query.getIp().trim().isEmpty()) {
            wrapper.like(SysLoginLog::getIp, query.getIp().trim());
        }
        wrapper.eq(query.getSuccess() != null, SysLoginLog::getSuccess, query.getSuccess());
        if (query.getBegin() != null) {
            wrapper.ge(SysLoginLog::getLoginTime, query.getBegin().atStartOfDay());
        }
        if (query.getEnd() != null) {
            wrapper.lt(SysLoginLog::getLoginTime, query.getEnd().plusDays(1).atStartOfDay());
        }
        QueryWrapperBuilder.applySort(wrapper, SORTS, query.getOrderBy(), query.getOrderDir(),
                SysLoginLog::getLoginTime);

        Page<SysLoginLog> page = new Page<>(QueryWrapperBuilder.page(query.getPage()),
                QueryWrapperBuilder.size(query.getSize()));
        return PageResult.of(loginLogMapper.selectPage(page, wrapper));
    }

    @Override
    public List<OpsStatVO.LoginTrend> trend(int days) {
        int span = days <= 0 ? 7 : Math.min(days, 90);
        Map<String, OpsStatVO.LoginTrend> byDay = new LinkedHashMap<>();
        for (OpsStatVO.LoginTrend point : opsStatMapper.loginTrend(span)) {
            byDay.put(point.getDate(), point);
        }
        List<OpsStatVO.LoginTrend> result = new ArrayList<>();
        LocalDate today = LocalDate.now();
        for (int i = span - 1; i >= 0; i--) {
            String day = today.minusDays(i).format(DAY);
            OpsStatVO.LoginTrend point = byDay.get(day);
            if (point == null) {
                point = new OpsStatVO.LoginTrend();
                point.setDate(day);
            }
            result.add(point);
        }
        return result;
    }

    @Override
    public long countRecentFails(String username, int minutes) {
        if (username == null || username.trim().isEmpty()) {
            return 0L;
        }
        return opsStatMapper.countRecentFails(username.trim(), minutes <= 0 ? 15 : minutes);
    }
}