package service;

import model.Customer;
import model.enums.BusinessTypeEnum;

import java.util.Map;
import java.util.concurrent.LinkedBlockingQueue;

public interface QueueMachineService {
    Customer generateNumber(BusinessTypeEnum type);

    Customer callNumber(int windowId);

    LinkedBlockingQueue<Customer> getQueueByType(BusinessTypeEnum type);

    void finishService(int windowId, Customer customer, int serviceSecond);

    void stopGenerate();

    void startGenerate();

    void resumeGenerate();

    void updateWindowStatus(int windowId, String customerNo, boolean isBusy);

    Map<Integer, WindowStatusInfo> getAllWindowStatus();

    // ==================== 已服务统计 ====================

    /**
     * 获取当日各类型已服务客户数
     */
    ServedCounts getServedCounts();

    /**
     * 已服务统计快照
     */
    class ServedCounts {
        private final int normal;
        private final int special;
        private final int vip;

        public ServedCounts(int normal, int special, int vip) {
            this.normal = normal;
            this.special = special;
            this.vip = vip;
        }

        public int getNormal() {
            return normal;
        }

        public int getSpecial() {
            return special;
        }

        public int getVip() {
            return vip;
        }

        public int getTotal() {
            return normal + special + vip;
        }
    }

    class WindowStatusInfo {
        private final int windowId;
        private final String currentCustomer;
        private final boolean busy;

        public WindowStatusInfo(int windowId, String currentCustomer, boolean busy) {
            this.windowId = windowId;
            this.currentCustomer = currentCustomer;
            this.busy = busy;
        }

        public int getWindowId() {
            return windowId;
        }

        public String getCurrentCustomer() {
            return currentCustomer;
        }

        public boolean isBusy() {
            return busy;
        }
    }
}