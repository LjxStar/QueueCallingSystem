package model;

import model.enums.BusinessTypeEnum;

import java.util.Date;

/**
 * 客户取号信息实体，对应 customer 数据表
 */
public class Customer {
    // 客户唯一流水号（主键）
    private String customerSerial;
    // 对外展示号 A001/B001/V001
    private String showNo;
    // 业务类型
    private BusinessTypeEnum businessType;
    // 取号时间
    private Date getNoTime;

    // 无参构造
    public Customer() {
    }

    // 全参构造
    public Customer(String customerSerial, String showNo, BusinessTypeEnum businessType, Date getNoTime) {
        this.customerSerial = customerSerial;
        this.showNo = showNo;
        this.businessType = businessType;
        this.getNoTime = getNoTime;
    }

    // Getter & Setter
    public String getCustomerSerial() {
        return customerSerial;
    }

    public void setCustomerSerial(String customerSerial) {
        this.customerSerial = customerSerial;
    }

    public String getShowNo() {
        return showNo;
    }

    public void setShowNo(String showNo) {
        this.showNo = showNo;
    }

    public BusinessTypeEnum getBusinessType() {
        return businessType;
    }

    public void setBusinessType(BusinessTypeEnum businessType) {
        this.businessType = businessType;
    }

    public Date getGetNoTime() {
        return getNoTime;
    }

    public void setGetNoTime(Date getNoTime) {
        this.getNoTime = getNoTime;
    }

    @Override
    public String toString() {
        return "Customer{" +
                "customerSerial='" + customerSerial + '\'' +
                ", showNo='" + showNo + '\'' +
                ", businessType=" + businessType.getDbValue() +
                ", getNoTime=" + getGetNoTime() +
                '}';
    }
}