package model.enums;

/**
 * 客户业务类型枚举，映射数据库ENUM('普通','特殊','VIP')
 */
public enum BusinessTypeEnum {
    NORMAL("普通", "A"),
    SPECIAL("特殊", "B"),
    VIP("VIP", "V");

    // 数据库存储中文值
    private final String dbValue;
    // 叫号前缀 A普通/B特殊/VVIP
    private final String prefix;

    BusinessTypeEnum(String dbValue, String prefix) {
        this.dbValue = dbValue;
        this.prefix = prefix;
    }

    /**
     * 根据数据库存储中文匹配枚举
     */
    public static BusinessTypeEnum getByDbValue(String dbValue) {
        for (BusinessTypeEnum type : values()) {
            if (type.getDbValue().equals(dbValue)) {
                return type;
            }
        }
        return null;
    }

    public String getDbValue() {
        return dbValue;
    }

    public String getPrefix() {
        return prefix;
    }
}