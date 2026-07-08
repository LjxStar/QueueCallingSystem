-- 1. 创建数据库
CREATE DATABASE IF NOT EXISTS queue_call_system DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE queue_call_system;

-- 2. 客户表 customer
DROP TABLE IF EXISTS customer;
CREATE TABLE customer (
    customer_serial VARCHAR(30) PRIMARY KEY COMMENT '客户唯一流水号（主键）',
    show_no VARCHAR(8) NOT NULL COMMENT '对外展示号 A001/B001/V001',
    business_type ENUM('普通','特殊','VIP') NOT NULL COMMENT '客户业务类型',
    get_no_time DATETIME NOT NULL COMMENT '取号时间',
    INDEX idx_showno (show_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='客户取号信息表';

-- 3. 业务办理记录表 business_record
DROP TABLE IF EXISTS business_record;
CREATE TABLE business_record (
    business_id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '业务记录主键',
    window_id TINYINT NOT NULL COMMENT '办理窗口编号 1~6',
    customer_serial VARCHAR(30) NOT NULL COMMENT '关联客户流水号',
    service_duration INT NOT NULL COMMENT '业务办理时长(单位：秒)',
    call_time DATETIME COMMENT '语音叫号时间',
    finish_time DATETIME COMMENT '业务办结时间',
    record_date DATE NOT NULL COMMENT '业务发生日期，用于每日统计',
    INDEX idx_customer (customer_serial),
    INDEX idx_record_date (record_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='业务办理明细记录表';

-- 4. 每日业务统计表 daily_stat
DROP TABLE IF EXISTS daily_stat;
CREATE TABLE daily_stat (
    stat_id INT AUTO_INCREMENT PRIMARY KEY COMMENT '统计主键',
    stat_date DATE NOT NULL UNIQUE COMMENT '统计日期，一天仅一条记录',
    total_count INT DEFAULT 0 COMMENT '当日总接待客户数',
    normal_count INT DEFAULT 0 COMMENT '普通客户数量',
    special_count INT DEFAULT 0 COMMENT '特殊客户数量',
    vip_count INT DEFAULT 0 COMMENT 'VIP客户数量',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '统计更新时间'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='每日业务汇总统计表';