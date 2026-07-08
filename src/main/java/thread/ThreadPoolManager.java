package thread;

import java.util.concurrent.*;

/**
 * 全局线程池管理器
 * 调度线程池：定时生成客户
 * 固定线程池：6个窗口业务办理
 */
public class ThreadPoolManager {
    // 单例
    private static final ThreadPoolManager INSTANCE = new ThreadPoolManager();

    // 定时调度线程池：生成客户
    private ScheduledExecutorService schedulePool;
    // 窗口业务线程池：6个窗口
    private ThreadPoolExecutor windowPool;

    private ThreadPoolManager() {
        // 初始化调度池
        schedulePool = Executors.newScheduledThreadPool(3);
        // 6个窗口固定线程池
        windowPool = (ThreadPoolExecutor) Executors.newFixedThreadPool(6);
    }

    public static ThreadPoolManager getInstance() {
        return INSTANCE;
    }

    // 启动定时生成客户任务，返回 ScheduledFuture 用于取消
    public ScheduledFuture<?> startCustomerTask(Runnable task, long delay, long period, TimeUnit unit) {
        return schedulePool.scheduleAtFixedRate(task, delay, period, unit);
    }

    // 提交窗口业务任务
    public void submitWindowTask(Runnable task) {
        windowPool.submit(task);
    }

    // 重启线程池（系统重新启动时调用）
    public void restart() {
        if (schedulePool == null || schedulePool.isShutdown()) {
            schedulePool = Executors.newScheduledThreadPool(3);
        }
        if (windowPool == null || windowPool.isShutdown()) {
            windowPool = (ThreadPoolExecutor) Executors.newFixedThreadPool(6);
        }
    }

    // 关闭所有线程池（系统退出调用）
    public void shutdownAll() {
        if (schedulePool != null && !schedulePool.isShutdown()) {
            schedulePool.shutdown();
            try {
                if (!schedulePool.awaitTermination(5, TimeUnit.SECONDS)) {
                    schedulePool.shutdownNow();
                }
            } catch (InterruptedException e) {
                schedulePool.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }
        if (windowPool != null && !windowPool.isShutdown()) {
            windowPool.shutdown();
            try {
                if (!windowPool.awaitTermination(5, TimeUnit.SECONDS)) {
                    windowPool.shutdownNow();
                }
            } catch (InterruptedException e) {
                windowPool.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }
    }
}