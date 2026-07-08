package model;

import java.util.Date;

/**
 * 每日业务汇总统计表实体，对应 daily_stat 数据表
 */
public class DailyStat {
    // 统计主键
    private Integer statId;
    // 统计日期
    private Date statDate;
    // 当日总接待人数
    private Integer totalCount;
    // 普通客户数
    private Integer normalCount;
    // 特殊客户数
    private Integer specialCount;
    // VIP客户数
    private Integer vipCount;
    // 数据更新时间
    private Date updateTime;

    public DailyStat() {
    }

    public DailyStat(Integer statId, Date statDate, Integer totalCount, Integer normalCount, Integer specialCount, Integer vipCount, Date updateTime) {
        this.statId = statId;
        this.statDate = statDate;
        this.totalCount = totalCount;
        this.normalCount = normalCount;
        this.specialCount = specialCount;
        this.vipCount = vipCount;
        this.updateTime = updateTime;
    }

    // Getter & Setter
    public Integer getStatId() {
        return statId;
    }

    public void setStatId(Integer statId) {
        this.statId = statId;
    }

    public Date getStatDate() {
        return statDate;
    }

    public void setStatDate(Date statDate) {
        this.statDate = statDate;
    }

    public Integer getTotalCount() {
        return totalCount;
    }

    public void setTotalCount(Integer totalCount) {
        this.totalCount = totalCount;
    }

    public Integer getNormalCount() {
        return normalCount;
    }

    public void setNormalCount(Integer normalCount) {
        this.normalCount = normalCount;
    }

    public Integer getSpecialCount() {
        return specialCount;
    }

    public void setSpecialCount(Integer specialCount) {
        this.specialCount = specialCount;
    }

    public Integer getVipCount() {
        return vipCount;
    }

    public void setVipCount(Integer vipCount) {
        this.vipCount = vipCount;
    }

    public Date getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(Date updateTime) {
        this.updateTime = updateTime;
    }

    @Override
    public String toString() {
        return "DailyStat{" +
                "statId=" + statId +
                ", statDate=" + statDate +
                ", totalCount=" + totalCount +
                ", normalCount=" + normalCount +
                ", specialCount=" + specialCount +
                ", vipCount=" + vipCount +
                ", updateTime=" + updateTime +
                '}';
    }
}