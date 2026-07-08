package model;

import java.util.Date;

/**
 * 业务办理明细实体，对应 business_record 数据表
 */
public class BusinessRecord {
    // 自增主键
    private Long businessId;
    // 窗口编号 1~6
    private Integer windowId;
    // 关联客户流水号
    private String customerSerial;
    // 业务办理时长(秒)
    private Integer serviceDuration;
    // 语音叫号时间
    private Date callTime;
    // 业务办结时间
    private Date finishTime;
    // 业务发生日期
    private Date recordDate;

    public BusinessRecord() {
    }

    public BusinessRecord(Long businessId, Integer windowId, String customerSerial, Integer serviceDuration, Date callTime, Date finishTime, Date recordDate) {
        this.businessId = businessId;
        this.windowId = windowId;
        this.customerSerial = customerSerial;
        this.serviceDuration = serviceDuration;
        this.callTime = callTime;
        this.finishTime = finishTime;
        this.recordDate = recordDate;
    }

    // Getter & Setter
    public Long getBusinessId() {
        return businessId;
    }

    public void setBusinessId(Long businessId) {
        this.businessId = businessId;
    }

    public Integer getWindowId() {
        return windowId;
    }

    public void setWindowId(Integer windowId) {
        this.windowId = windowId;
    }

    public String getCustomerSerial() {
        return customerSerial;
    }

    public void setCustomerSerial(String customerSerial) {
        this.customerSerial = customerSerial;
    }

    public Integer getServiceDuration() {
        return serviceDuration;
    }

    public void setServiceDuration(Integer serviceDuration) {
        this.serviceDuration = serviceDuration;
    }

    public Date getCallTime() {
        return callTime;
    }

    public void setCallTime(Date callTime) {
        this.callTime = callTime;
    }

    public Date getFinishTime() {
        return finishTime;
    }

    public void setFinishTime(Date finishTime) {
        this.finishTime = finishTime;
    }

    public Date getRecordDate() {
        return recordDate;
    }

    public void setRecordDate(Date recordDate) {
        this.recordDate = recordDate;
    }

    @Override
    public String toString() {
        return "BusinessRecord{" +
                "businessId=" + businessId +
                ", windowId=" + windowId +
                ", customerSerial='" + customerSerial + '\'' +
                ", serviceDuration=" + serviceDuration +
                ", callTime=" + callTime +
                ", finishTime=" + finishTime +
                ", recordDate=" + recordDate +
                '}';
    }
}