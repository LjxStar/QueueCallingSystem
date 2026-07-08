package service.impl;

import dao.BusinessRecordDao;
import model.BusinessRecord;
import service.BusinessRecordService;

import java.util.List;

public class BusinessRecordServiceImpl implements BusinessRecordService {
    private final BusinessRecordDao recordDao = new BusinessRecordDao();

    @Override
    public boolean addBusinessRecord(BusinessRecord record) {
        int rows = recordDao.insert(record);
        return rows > 0;
    }

    @Override
    public List<BusinessRecord> listRecordByDate(String date) {
        return recordDao.listByDate(date);
    }

    @Override
    public int countTypeByDate(String typeDbValue, String date) {
        return recordDao.countByTypeAndDate(typeDbValue, date);
    }
}