package com.lab.emp.ops.mapper;

import com.lab.emp.ops.vo.OpsStatVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 统计看板的聚合查询。
 * <p>这些 SQL 用到了 GROUP BY、窗口函数、条件聚合与多表 LEFT JOIN，
 * 与业务表的单表 CRUD 分开放在 XML 里维护，避免 Service 中出现字符串拼接的 SQL。</p>
 */
@Mapper
public interface OpsStatMapper {

    /** 顶部指标卡，一次往返取回全部计数 */
    OpsStatVO.Overview overview();

    /** 文章状态分布（含阅读量合计） */
    List<OpsStatVO.StatusCount> statusDistribution();

    /** 分类文章数 TOP N */
    List<OpsStatVO.CategoryCount> topCategories(@Param("limit") int limit);

    /** 近 N 天发布趋势，缺数据的日期由 Service 补齐 */
    List<OpsStatVO.TrendPoint> publishTrend(@Param("days") int days);

    /** 近 N 天登录趋势（成功与失败分开） */
    List<OpsStatVO.LoginTrend> loginTrend(@Param("days") int days);

    /** 近 N 天活跃用户排行 */
    List<OpsStatVO.ActiveUser> activeUsers(@Param("days") int days, @Param("limit") int limit);

    /** 近 N 天接口耗时：按模块聚合，p95 用窗口函数 */
    List<OpsStatVO.ApiCost> apiCost(@Param("days") int days);

    /** 近 N 天各模块调用量 */
    List<OpsStatVO.ModuleCount> moduleCount(@Param("days") int days);

    /** 风控：某账号最近 N 分钟的失败次数 */
    long countRecentFails(@Param("username") String username, @Param("minutes") int minutes);
}