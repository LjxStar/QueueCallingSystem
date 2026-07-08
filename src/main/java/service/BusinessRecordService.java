package service;

import model.BusinessRecord;

import java.util.List;

public interface BusinessRecordService {
    // 保存业务办理记录
    boolean addBusinessRecord(BusinessRecord record);

    // 查询指定日期全部业务记录
    List<BusinessRecord> listRecordByDate(String date);

    // 统计某日某类型客户办理数量
    int countTypeByDate(String typeDbValue, String date);
}