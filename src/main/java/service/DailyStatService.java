package service;

import model.DailyStat;

public interface DailyStatService {
    // 根据日期获取当日统计
    DailyStat getStatByDate(String date);

    // 自动更新当日统计（核心统计方法）
    void refreshTodayStat();

    // 新增统计记录
    boolean addStat(DailyStat stat);

    // 更新统计记录
    boolean updateStat(DailyStat stat);
}