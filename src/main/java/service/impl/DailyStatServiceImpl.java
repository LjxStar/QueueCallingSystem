package service.impl;

import dao.DailyStatDao;
import model.DailyStat;
import model.enums.BusinessTypeEnum;
import service.BusinessRecordService;
import service.DailyStatService;
import utils.DateUtil;

import java.util.Date;

public class DailyStatServiceImpl implements DailyStatService {
    private final DailyStatDao statDao = new DailyStatDao();
    private final BusinessRecordService recordService = new BusinessRecordServiceImpl();

    @Override
    public DailyStat getStatByDate(String date) {
        return statDao.findByDate(date);
    }

    @Override
    public void refreshTodayStat() {
        String today = DateUtil.getTodayStr();
        int normal = recordService.countTypeByDate(BusinessTypeEnum.NORMAL.getDbValue(), today);
        int special = recordService.countTypeByDate(BusinessTypeEnum.SPECIAL.getDbValue(), today);
        int vip = recordService.countTypeByDate(BusinessTypeEnum.VIP.getDbValue(), today);
        int total = normal + special + vip;

        DailyStat stat = getStatByDate(today);
        if (stat == null) {
            stat = new DailyStat();
            stat.setStatDate(new Date());
            stat.setTotalCount(total);
            stat.setNormalCount(normal);
            stat.setSpecialCount(special);
            stat.setVipCount(vip);
            addStat(stat);
        } else {
            stat.setTotalCount(total);
            stat.setNormalCount(normal);
            stat.setSpecialCount(special);
            stat.setVipCount(vip);
            updateStat(stat);
        }
    }

    @Override
    public boolean addStat(DailyStat stat) {
        int rows = statDao.insert(stat);
        return rows > 0;
    }

    @Override
    public boolean updateStat(DailyStat stat) {
        int rows = statDao.update(stat);
        return rows > 0;
    }
}
