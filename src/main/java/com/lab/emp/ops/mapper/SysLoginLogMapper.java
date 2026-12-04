package com.lab.emp.ops.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lab.emp.ops.entity.SysLoginLog;
import org.apache.ibatis.annotations.Mapper;

/**
 * 登录日志 Mapper：写入与分页查询都在 Service 里用 Wrapper 完成，
 * 这里只保留 BaseMapper 能力，另有风控用的统计查询见 {@link OpsStatMapper}。
 */
@Mapper
public interface SysLoginLogMapper extends BaseMapper<SysLoginLog> {
}