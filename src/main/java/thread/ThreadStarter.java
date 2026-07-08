package thread;

import model.enums.BusinessTypeEnum;

import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

/**
 * 系统线程统一启动入口，供主界面调用
 * 普通:特殊:VIP = 6:3:1，分别每1秒/3秒/6秒自动生成对应类型客户
 */
public class ThreadStarter {

    // ==================== 可配置的客户生成间隔(秒) ====================
    /**
     * 普通客户生成间隔：每1秒生成一个
     */
    public static final int NORMAL_GEN_INTERVAL = 1;
    /**
     * 特殊客户生成间隔：每3秒生成一个
     */
    public static final int SPECIAL_GEN_INTERVAL = 3;
    /**
     * VIP客户生成间隔：每6秒生成一个
     */
    public static final int VIP_GEN_INTERVAL = 6;
    private static final ThreadPoolManager poolManager = ThreadPoolManager.getInstance();
    // 保存6个窗口任务引用，用于停止
    private static WindowServiceTask[] windowTasks = new WindowServiceTask[6];

    // 保存3个客户生成定时任务引用，用于取消
    private static ScheduledFuture<?>[] genFutures = new ScheduledFuture<?>[3];

    /**
     * 启动全部线程：三类客户生成线程 + 6个窗口办理线程
     */
    public static void startAllThread() {
        // 0. 重启线程池（支持停止后重新启动）
        poolManager.restart();

        // 1. 启动三种客户生成调度任务（按配置间隔自动生成对应类型客户）
        genFutures[0] = poolManager.startCustomerTask(
                new CustomerGenerateTask(BusinessTypeEnum.NORMAL),
                0, NORMAL_GEN_INTERVAL, TimeUnit.SECONDS);

        genFutures[1] = poolManager.startCustomerTask(
                new CustomerGenerateTask(BusinessTypeEnum.SPECIAL),
                0, SPECIAL_GEN_INTERVAL, TimeUnit.SECONDS);

        genFutures[2] = poolManager.startCustomerTask(
                new CustomerGenerateTask(BusinessTypeEnum.VIP),
                0, VIP_GEN_INTERVAL, TimeUnit.SECONDS);

        // 2. 启动6个窗口办理线程
        for (int i = 0; i < 6; i++) {
            int windowNum = i + 1;
            WindowServiceTask task = new WindowServiceTask(windowNum);
            windowTasks[i] = task;
            poolManager.submitWindowTask(task);
        }
    }

    /**
     * 停止所有线程（含线程池关闭，可能阻塞，建议用 stopWindowTasks + shutdownPools）
     */
    public static void stopAllThread() {
        stopWindowTasks();
        shutdownPools();
    }

    /**
     * 停止窗口循环（非阻塞，仅设置停止标志位）
     */
    public static void stopWindowTasks() {
        for (WindowServiceTask task : windowTasks) {
            if (task != null) {
                task.stop();
            }
        }
    }

    /**
     * 关闭线程池（可能阻塞，建议在后台线程调用）
     */
    public static void shutdownPools() {
        poolManager.shutdownAll();
    }

    /**
     * 仅停止窗口自动叫号服务，客户生成继续运行。
     * 使用软停止：窗口会把当前正在办理的客户服务完，然后自动转为空闲，
     * 不会再从队列拉取新客户。停止后可重新调用 startAutoCalling() 恢复。
     */
    public static void stopAutoCalling() {
        for (WindowServiceTask task : windowTasks) {
            if (task != null) {
                task.softStop();
            }
        }
    }

    /**
     * 恢复窗口自动叫号服务，客户生成始终在运行
     */
    public static void startAutoCalling() {
        // 重新启动6个窗口办理线程
        for (int i = 0; i < 6; i++) {
            int windowNum = i + 1;
            WindowServiceTask task = new WindowServiceTask(windowNum);
            windowTasks[i] = task;
            poolManager.submitWindowTask(task);
        }
    }
}
