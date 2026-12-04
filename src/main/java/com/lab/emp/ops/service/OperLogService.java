package com.lab.emp.ops.service;

import com.lab.emp.common.PageResult;
import com.lab.emp.entity.SysLog;
import com.lab.emp.ops.dto.OperLogQueryDTO;

import java.io.IOException;
import java.io.Writer;
import java.util.List;

/**
 * 操作日志服务（模块③）：异步落库、多条件查询、详情、CSV 导出、批量清理。
 */
public interface OperLogService {

    /** 异步入队：切面线程不被数据库 IO 拖慢，队列满时降级为直接落库 */
    void asyncSave(SysLog entry);

    PageResult<SysLog> pageQuery(OperLogQueryDTO query);

    SysLog detail(Long logId);

    /** 把符合条件的日志写成 CSV（UTF-8 BOM 由调用方写入响应头，这里只写正文） */
    int exportCsv(OperLogQueryDTO query, Writer writer) throws IOException;

    /** 按主键批量删除，返回实际删除条数 */
    int deleteByIds(List<Long> logIds);

    /** 清理 N 天之前的日志，返回删除条数 */
    int deleteBefore(int days);
}