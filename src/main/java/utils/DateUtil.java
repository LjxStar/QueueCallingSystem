package utils;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * 日期格式化、转换工具（ThreadLocal保证线程安全）
 */
public class DateUtil {
    public static final String DATE_PATTERN = "yyyy-MM-dd";
    public static final String DATETIME_PATTERN = "yyyy-MM-dd HH:mm:ss";

    private static final ThreadLocal<SimpleDateFormat> dateSdfTL =
            ThreadLocal.withInitial(() -> new SimpleDateFormat(DATE_PATTERN));

    private static final ThreadLocal<SimpleDateFormat> datetimeSdfTL =
            ThreadLocal.withInitial(() -> new SimpleDateFormat(DATETIME_PATTERN));

    public static String formatDate(Date date) {
        if (date == null) return null;
        return dateSdfTL.get().format(date);
    }

    public static String formatDateTime(Date date) {
        if (date == null) return null;
        return datetimeSdfTL.get().format(date);
    }

    public static Date parseDate(String dateStr) {
        try {
            return dateSdfTL.get().parse(dateStr);
        } catch (ParseException e) {
            e.printStackTrace();
            return null;
        }
    }

    public static Date parseDateTime(String datetimeStr) {
        try {
            return datetimeSdfTL.get().parse(datetimeStr);
        } catch (ParseException e) {
            e.printStackTrace();
            return null;
        }
    }

    public static String getTodayStr() {
        return formatDate(new Date());
    }
}
