package com.lab.emp.ops.vo;

import java.util.List;

/**
 * 统计看板的数据载体集合。
 * <p>用嵌套类集中放置，避免为每个统计图建一个只有三四个字段的独立文件；
 * 对外 JSON 结构分别是 overview / trend / topCategories / activeUsers / apiCost / modules。</p>
 */
public final class OpsStatVO {

    private OpsStatVO() {
    }

    /** 控制台顶部指标卡 */
    public static class Overview {
        private long totalArticles;
        private long totalCategories;
        private long totalUsers;
        private long totalLogs;
        private long todayLogs;
        private long todayLogins;
        private long todayLoginFails;
        private long todayErrors;
        private Integer avgCostToday;
        private Integer maxCostToday;

        public long getTotalArticles() { return totalArticles; }
        public void setTotalArticles(long totalArticles) { this.totalArticles = totalArticles; }

        public long getTotalCategories() { return totalCategories; }
        public void setTotalCategories(long totalCategories) { this.totalCategories = totalCategories; }

        public long getTotalUsers() { return totalUsers; }
        public void setTotalUsers(long totalUsers) { this.totalUsers = totalUsers; }

        public long getTotalLogs() { return totalLogs; }
        public void setTotalLogs(long totalLogs) { this.totalLogs = totalLogs; }

        public long getTodayLogs() { return todayLogs; }
        public void setTodayLogs(long todayLogs) { this.todayLogs = todayLogs; }

        public long getTodayLogins() { return todayLogins; }
        public void setTodayLogins(long todayLogins) { this.todayLogins = todayLogins; }

        public long getTodayLoginFails() { return todayLoginFails; }
        public void setTodayLoginFails(long todayLoginFails) { this.todayLoginFails = todayLoginFails; }

        public long getTodayErrors() { return todayErrors; }
        public void setTodayErrors(long todayErrors) { this.todayErrors = todayErrors; }

        public Integer getAvgCostToday() { return avgCostToday; }
        public void setAvgCostToday(Integer avgCostToday) { this.avgCostToday = avgCostToday; }

        public Integer getMaxCostToday() { return maxCostToday; }
        public void setMaxCostToday(Integer maxCostToday) { this.maxCostToday = maxCostToday; }
    }

    /** 文章状态分布 */
    public static class StatusCount {
        private String status;
        private String statusText;
        private long count;
        private long views;

        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }

        public String getStatusText() { return statusText; }
        public void setStatusText(String statusText) { this.statusText = statusText; }

        public long getCount() { return count; }
        public void setCount(long count) { this.count = count; }

        public long getViews() { return views; }
        public void setViews(long views) { this.views = views; }
    }

    /** 分类文章数 TOP N */
    public static class CategoryCount {
        private Integer categoryId;
        private String categoryName;
        private long count;
        private long views;

        public Integer getCategoryId() { return categoryId; }
        public void setCategoryId(Integer categoryId) { this.categoryId = categoryId; }

        public String getCategoryName() { return categoryName; }
        public void setCategoryName(String categoryName) { this.categoryName = categoryName; }

        public long getCount() { return count; }
        public void setCount(long count) { this.count = count; }

        public long getViews() { return views; }
        public void setViews(long views) { this.views = views; }
    }

    /** 发布趋势的一天 */
    public static class TrendPoint {
        private String date;
        private long count;
        private long views;

        public String getDate() { return date; }
        public void setDate(String date) { this.date = date; }

        public long getCount() { return count; }
        public void setCount(long count) { this.count = count; }

        public long getViews() { return views; }
        public void setViews(long views) { this.views = views; }
    }

    /** 登录趋势的一天 */
    public static class LoginTrend {
        private String date;
        private long successCount;
        private long failCount;

        public String getDate() { return date; }
        public void setDate(String date) { this.date = date; }

        public long getSuccessCount() { return successCount; }
        public void setSuccessCount(long successCount) { this.successCount = successCount; }

        public long getFailCount() { return failCount; }
        public void setFailCount(long failCount) { this.failCount = failCount; }
    }

    /** 活跃用户：窗口期内操作次数排行 */
    public static class ActiveUser {
        private Integer userId;
        private String username;
        private String realName;
        private long opCount;
        private long errorCount;

        public Integer getUserId() { return userId; }
        public void setUserId(Integer userId) { this.userId = userId; }

        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }

        public String getRealName() { return realName; }
        public void setRealName(String realName) { this.realName = realName; }

        public long getOpCount() { return opCount; }
        public void setOpCount(long opCount) { this.opCount = opCount; }

        public long getErrorCount() { return errorCount; }
        public void setErrorCount(long errorCount) { this.errorCount = errorCount; }
    }

    /** 接口耗时：按模块聚合，p95 用窗口函数算 */
    public static class ApiCost {
        private String module;
        private long calls;
        private Integer avgCost;
        private Integer maxCost;
        private Integer p95Cost;
        private long errorCalls;

        public String getModule() { return module; }
        public void setModule(String module) { this.module = module; }

        public long getCalls() { return calls; }
        public void setCalls(long calls) { this.calls = calls; }

        public Integer getAvgCost() { return avgCost; }
        public void setAvgCost(Integer avgCost) { this.avgCost = avgCost; }

        public Integer getMaxCost() { return maxCost; }
        public void setMaxCost(Integer maxCost) { this.maxCost = maxCost; }

        public Integer getP95Cost() { return p95Cost; }
        public void setP95Cost(Integer p95Cost) { this.p95Cost = p95Cost; }

        public long getErrorCalls() { return errorCalls; }
        public void setErrorCalls(long errorCalls) { this.errorCalls = errorCalls; }
    }

    /** 模块调用量 */
    public static class ModuleCount {
        private String module;
        private long count;

        public String getModule() { return module; }
        public void setModule(String module) { this.module = module; }

        public long getCount() { return count; }
        public void setCount(long count) { this.count = count; }
    }

    /** 系统监控：进程与数据库连通性 */
    public static class Monitor {
        private String javaVersion;
        private String osName;
        private long uptimeSeconds;
        private boolean dbOk;
        private long dbLatencyMs;
        private int threadCount;
        private long heapUsedMb;
        private long heapMaxMb;
        private long logTableRows;
        private long loginLogTableRows;
        private List<String> notes;

        public String getJavaVersion() { return javaVersion; }
        public void setJavaVersion(String javaVersion) { this.javaVersion = javaVersion; }

        public String getOsName() { return osName; }
        public void setOsName(String osName) { this.osName = osName; }

        public long getUptimeSeconds() { return uptimeSeconds; }
        public void setUptimeSeconds(long uptimeSeconds) { this.uptimeSeconds = uptimeSeconds; }

        public boolean isDbOk() { return dbOk; }
        public void setDbOk(boolean dbOk) { this.dbOk = dbOk; }

        public long getDbLatencyMs() { return dbLatencyMs; }
        public void setDbLatencyMs(long dbLatencyMs) { this.dbLatencyMs = dbLatencyMs; }

        public int getThreadCount() { return threadCount; }
        public void setThreadCount(int threadCount) { this.threadCount = threadCount; }

        public long getHeapUsedMb() { return heapUsedMb; }
        public void setHeapUsedMb(long heapUsedMb) { this.heapUsedMb = heapUsedMb; }

        public long getHeapMaxMb() { return heapMaxMb; }
        public void setHeapMaxMb(long heapMaxMb) { this.heapMaxMb = heapMaxMb; }

        public long getLogTableRows() { return logTableRows; }
        public void setLogTableRows(long logTableRows) { this.logTableRows = logTableRows; }

        public long getLoginLogTableRows() { return loginLogTableRows; }
        public void setLoginLogTableRows(long loginLogTableRows) { this.loginLogTableRows = loginLogTableRows; }

        public List<String> getNotes() { return notes; }
        public void setNotes(List<String> notes) { this.notes = notes; }
    }

    /** 统计看板：一次请求返回全部图表数据，前端不必串行发九个请求 */
    public static class Dashboard {
        private Overview overview;
        private List<StatusCount> statusDistribution;
        private List<CategoryCount> topCategories;
        private List<TrendPoint> publishTrend;
        private List<LoginTrend> loginTrend;
        private List<ActiveUser> activeUsers;
        private List<ApiCost> apiCost;
        private List<ModuleCount> moduleCount;
        private int days;
        private String generatedAt;

        public Overview getOverview() { return overview; }
        public void setOverview(Overview overview) { this.overview = overview; }

        public List<StatusCount> getStatusDistribution() { return statusDistribution; }
        public void setStatusDistribution(List<StatusCount> statusDistribution) { this.statusDistribution = statusDistribution; }

        public List<CategoryCount> getTopCategories() { return topCategories; }
        public void setTopCategories(List<CategoryCount> topCategories) { this.topCategories = topCategories; }

        public List<TrendPoint> getPublishTrend() { return publishTrend; }
        public void setPublishTrend(List<TrendPoint> publishTrend) { this.publishTrend = publishTrend; }

        public List<LoginTrend> getLoginTrend() { return loginTrend; }
        public void setLoginTrend(List<LoginTrend> loginTrend) { this.loginTrend = loginTrend; }

        public List<ActiveUser> getActiveUsers() { return activeUsers; }
        public void setActiveUsers(List<ActiveUser> activeUsers) { this.activeUsers = activeUsers; }

        public List<ApiCost> getApiCost() { return apiCost; }
        public void setApiCost(List<ApiCost> apiCost) { this.apiCost = apiCost; }

        public List<ModuleCount> getModuleCount() { return moduleCount; }
        public void setModuleCount(List<ModuleCount> moduleCount) { this.moduleCount = moduleCount; }

        public int getDays() { return days; }
        public void setDays(int days) { this.days = days; }

        public String getGeneratedAt() { return generatedAt; }
        public void setGeneratedAt(String generatedAt) { this.generatedAt = generatedAt; }
    }
}