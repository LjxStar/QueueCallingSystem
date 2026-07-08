package utils;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Log4j2日志工具，系统操作、业务记录归档输出
 */
public class LogUtil {
    // 获取当前类日志对象
    private static final Logger logger = LogManager.getLogger(LogUtil.class);

    public static void debug(String msg) {
        logger.debug(msg);
    }

    public static void info(String msg) {
        logger.info(msg);
    }

    public static void warn(String msg) {
        logger.warn(msg);
    }

    public static void error(String msg) {
        logger.error(msg);
    }

    public static void error(String msg, Exception e) {
        logger.error(msg, e);
    }
}