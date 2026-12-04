package com.lab.emp.ops.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.support.SFunction;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lab.emp.common.BusinessException;
import com.lab.emp.common.PageResult;
import com.lab.emp.common.ResultCode;
import com.lab.emp.entity.SysLog;
import com.lab.emp.mapper.SysLogMapper;
import com.lab.emp.ops.common.QueryWrapperBuilder;
import com.lab.emp.ops.dto.OperLogQueryDTO;
import com.lab.emp.ops.service.OperLogService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.Writer;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 操作日志实现。
 * <p>写日志是"旁路"动作：用单线程有界队列异步落库，队列满时丢弃最旧任务并降级为同步写，
 * 保证日志本身永远不会把业务请求拖垮。查询接口的排序键走白名单，避免 order by 注入。</p>
 */
@Service
public class OperLogServiceImpl implements OperLogService, DisposableBean {

    private static final Logger log = LoggerFactory.getLogger(OperLogServiceImpl.class);
    private static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final int DEFAULT_CLEAN_DAYS = 30;

    private static final Map<String, SFunction<SysLog, ?>> SORTS = new LinkedHashMap<>();

    static {
        SORTS.put("createTime", SysLog::getCreateTime);
        SORTS.put("costMs", SysLog::getCostMs);
        SORTS.put("logId", SysLog::getLogId);
    }

    private final SysLogMapper sysLogMapper;
    private final AtomicLong dropped = new AtomicLong();

    private final ThreadPoolExecutor writer = new ThreadPoolExecutor(
            1, 1, 0L, TimeUnit.MILLISECONDS,
            new ArrayBlockingQueue<>(1000),
            r -> {
                Thread t = new Thread(r, "ops-log-writer");
                t.setDaemon(true);
                return t;
            },
            new ThreadPoolExecutor.DiscardOldestPolicy());

    public OperLogServiceImpl(SysLogMapper sysLogMapper) {
        this.sysLogMapper = sysLogMapper;
    }

    @Override
    public void asyncSave(SysLog entry) {
        try {
            writer.execute(() -> saveQuietly(entry));
        } catch (RejectedExecutionException e) {
            // 队列满且线程池已关闭：退回同步写，宁可慢一点也不丢日志
            saveQuietly(entry);
        }
    }

    private void saveQuietly(SysLog entry) {
        try {
            sysLogMapper.insert(entry);
        } catch (RuntimeException e) {
            dropped.incrementAndGet();
            log.warn("操作日志落库失败（已忽略，不影响业务）：uri={}, err={}",
                    entry.getRequestUri(), e.getMessage());
        }
    }

    @Override
    public PageResult<SysLog> pageQuery(OperLogQueryDTO query) {
        LambdaQueryWrapper<SysLog> wrapper = buildWrapper(query);
        QueryWrapperBuilder.applySort(wrapper, SORTS, query.getOrderBy(), query.getOrderDir(),
                SysLog::getCreateTime);
        Page<SysLog> page = new Page<>(QueryWrapperBuilder.page(query.getPage()),
                QueryWrapperBuilder.size(query.getSize()));
        return PageResult.of(sysLogMapper.selectPage(page, wrapper));
    }

    private LambdaQueryWrapper<SysLog> buildWrapper(OperLogQueryDTO query) {
        LambdaQueryWrapper<SysLog> wrapper = new LambdaQueryWrapper<>();
        String keyword = QueryWrapperBuilder.escapeLike(query.getKeyword());
        if (query.getModule() != null && !query.getModule().trim().isEmpty()) {
            wrapper.eq(SysLog::getModule, query.getModule().trim());
        }
        if (query.getUsername() != null && !query.getUsername().trim().isEmpty()) {
            wrapper.like(SysLog::getUsername, query.getUsername().trim());
        }
        if (query.getUri() != null && !query.getUri().trim().isEmpty()) {
            wrapper.like(SysLog::getRequestUri, query.getUri().trim());
        }
        wrapper.eq(query.getStatus() != null, SysLog::getStatus, query.getStatus());
        wrapper.ge(query.getMinCost() != null, SysLog::getCostMs, query.getMinCost());
        if (query.getBegin() != null) {
            wrapper.ge(SysLog::getCreateTime, query.getBegin().atStartOfDay());
        }
        if (query.getEnd() != null) {
            // end 是"含当天"的语义，用 < 次日零点避免丢当天的记录
            wrapper.lt(SysLog::getCreateTime, query.getEnd().plusDays(1).atStartOfDay());
        }
        if (keyword != null) {
            wrapper.and(w -> w.like(SysLog::getParams, keyword).or().like(SysLog::getErrorMsg, keyword));
        }
        return wrapper;
    }

    @Override
    public SysLog detail(Long logId) {
        SysLog entry = sysLogMapper.selectById(logId);
        if (entry == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "日志不存在，编号=" + logId);
        }
        return entry;
    }

    @Override
    public int exportCsv(OperLogQueryDTO query, Writer out) throws IOException {
        LambdaQueryWrapper<SysLog> wrapper = buildWrapper(query);
        QueryWrapperBuilder.applySort(wrapper, SORTS, query.getOrderBy(), query.getOrderDir(),
                SysLog::getCreateTime);
        List<SysLog> rows = sysLogMapper.selectList(wrapper);

        out.write("日志ID,时间,模块,操作,请求方法,URI,操作人,IP,耗时(ms),结果,结果码,参数,异常\n");
        for (SysLog row : rows) {
            out.write(csv(row.getLogId()));
            out.write(',');
            out.write(csv(row.getCreateTime() == null ? "" : row.getCreateTime().format(TS)));
            out.write(',');
            out.write(csv(row.getModule()));
            out.write(',');
            out.write(csv(row.getOperation()));
            out.write(',');
            out.write(csv(row.getMethod()));
            out.write(',');
            out.write(csv(row.getRequestUri()));
            out.write(',');
            out.write(csv(row.getUsername()));
            out.write(',');
            out.write(csv(row.getIp()));
            out.write(',');
            out.write(csv(row.getCostMs()));
            out.write(',');
            out.write(row.getStatus() != null && row.getStatus() == 1 ? "成功" : "失败");
            out.write(',');
            out.write(csv(row.getResultCode()));
            out.write(',');
            out.write(csv(row.getParams()));
            out.write(',');
            out.write(csv(row.getErrorMsg()));
            out.write('\n');
        }
        out.flush();
        return rows.size();
    }

    private static String csv(Object value) {
        if (value == null) {
            return "";
        }
        String text = String.valueOf(value);
        if (text.indexOf(',') < 0 && text.indexOf('"') < 0
                && text.indexOf('\n') < 0 && text.indexOf('\r') < 0) {
            return text;
        }
        return '"' + text.replace("\"", "\"\"") + '"';
    }

    @Override
    public int deleteByIds(List<Long> logIds) {
        if (logIds == null || logIds.isEmpty()) {
            throw new BusinessException(ResultCode.PARAM_ERROR.getCode(), "请选择要删除的日志");
        }
        return sysLogMapper.deleteBatchIds(logIds);
    }

    @Override
    public int deleteBefore(int days) {
        int safeDays = days <= 0 ? DEFAULT_CLEAN_DAYS : days;
        LocalDateTime deadline = LocalDateTime.now().minusDays(safeDays);
        return sysLogMapper.delete(new LambdaQueryWrapper<SysLog>().lt(SysLog::getCreateTime, deadline));
    }

    @Override
    public void destroy() {
        writer.shutdown();
        try {
            if (!writer.awaitTermination(5, TimeUnit.SECONDS)) {
                writer.shutdownNow();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            writer.shutdownNow();
        }
        if (dropped.get() > 0) {
            log.warn("操作日志写入失败条数：{}", dropped.get());
        }
    }
}