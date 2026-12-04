package com.lab.emp.ops.dto;

import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/**
 * 操作日志查询条件。
 * <p>所有字段都可空，空即不加该条件；page/size 由 Service 归一化，
 * orderBy 只接受白名单键（createTime / costMs / logId），避免拼接 SQL。</p>
 */
public class OperLogQueryDTO {

    private String module;
    private String username;
    private String uri;
    /** 匹配 params 或 error_msg */
    private String keyword;
    /** 1 成功 / 0 失败 */
    private Integer status;
    private Integer minCost;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate begin;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate end;

    private Integer page = 1;
    private Integer size = 10;
    private String orderBy = "createTime";
    private String orderDir = "desc";

    public String getModule() { return module; }
    public void setModule(String module) { this.module = module; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getUri() { return uri; }
    public void setUri(String uri) { this.uri = uri; }

    public String getKeyword() { return keyword; }
    public void setKeyword(String keyword) { this.keyword = keyword; }

    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }

    public Integer getMinCost() { return minCost; }
    public void setMinCost(Integer minCost) { this.minCost = minCost; }

    public LocalDate getBegin() { return begin; }
    public void setBegin(LocalDate begin) { this.begin = begin; }

    public LocalDate getEnd() { return end; }
    public void setEnd(LocalDate end) { this.end = end; }

    public Integer getPage() { return page; }
    public void setPage(Integer page) { this.page = page; }

    public Integer getSize() { return size; }
    public void setSize(Integer size) { this.size = size; }

    public String getOrderBy() { return orderBy; }
    public void setOrderBy(String orderBy) { this.orderBy = orderBy; }

    public String getOrderDir() { return orderDir; }
    public void setOrderDir(String orderDir) { this.orderDir = orderDir; }
}