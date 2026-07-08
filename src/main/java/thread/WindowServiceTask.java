package thread;

import model.Customer;
import service.QueueMachineService;
import utils.LogUtil;
import utils.QueueMachineSingleton;

import java.util.Random;

/**
 * 窗口后台循环线程：持续尝试叫号、模拟办理业务
 * 当队列全部为空时短暂休眠后重试，确保所有窗口保持活跃
 */
public class WindowServiceTask implements Runnable {
    private final int windowId;
    private final QueueMachineService machine;
    private final Random random;
    private volatile boolean running = true;
    private Thread currentThread;

    public WindowServiceTask(int windowId) {
        this.windowId = windowId;
        this.machine = QueueMachineSingleton.getInstance();
        this.random = new Random();
    }

    /**
     * 停止窗口线程（中断sleep使其立即响应，用于系统关闭）
     */
    public void stop() {
        this.running = false;
        if (currentThread != null) {
            currentThread.interrupt();
        }
    }

    /**
     * 软停止：仅设置停止标志，不中断线程。
     * 窗口会把当前正在办理的客户服务完成后自然退出循环，
     * 服务完成时自动将窗口状态重置为空闲。
     */
    public void softStop() {
        this.running = false;
    }

    @Override
    public void run() {
        currentThread = Thread.currentThread();
        LogUtil.info("窗口" + windowId + " 业务线程已启动");

        while (running) {
            try {
                Customer customer = machine.callNumber(windowId);

                if (customer == null) {
                    machine.updateWindowStatus(windowId, "无", false);
                    Thread.sleep(200);
                    continue;
                }

                LogUtil.info("窗口" + windowId + " 开始受理: " + customer.getShowNo());
                machine.updateWindowStatus(windowId, customer.getShowNo(), true);

                // 模拟业务办理时长 2~10 秒
                int workSecond = random.nextInt(9) + 2;
                Thread.sleep(workSecond * 1000L);

                machine.finishService(windowId, customer, workSecond);
                machine.updateWindowStatus(windowId, "无", false);

                LogUtil.info("窗口" + windowId + " 办结完成");

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt(); // 恢复中断标志
                break;
            } catch (Exception e) {
                LogUtil.error("窗口" + windowId + " 业务异常", e);
            }
        }
        currentThread = null;
    }
}
