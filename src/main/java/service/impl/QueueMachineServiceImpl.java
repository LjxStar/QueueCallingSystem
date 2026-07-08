package service.impl;

import model.BusinessRecord;
import model.Customer;
import model.enums.BusinessTypeEnum;
import service.BusinessRecordService;
import service.CustomerService;
import service.DailyStatService;
import service.QueueMachineService;
import utils.LogUtil;
import utils.VoiceUtil;

import java.util.Date;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

public class QueueMachineServiceImpl implements QueueMachineService {
    // 内存三大队列，线程安全
    private final LinkedBlockingQueue<Customer> normalQueue = new LinkedBlockingQueue<>();
    private final LinkedBlockingQueue<Customer> specialQueue = new LinkedBlockingQueue<>();
    private final LinkedBlockingQueue<Customer> vipQueue = new LinkedBlockingQueue<>();

    // 各类型当日序号计数器（线程安全）
    private final AtomicInteger normalSeq = new AtomicInteger(0);
    private final AtomicInteger specialSeq = new AtomicInteger(0);
    private final AtomicInteger vipSeq = new AtomicInteger(0);

    // 各类型当日已服务计数器（线程安全）
    private final AtomicInteger normalServed = new AtomicInteger(0);
    private final AtomicInteger specialServed = new AtomicInteger(0);
    private final AtomicInteger vipServed = new AtomicInteger(0);
    // 依赖Service
    private final CustomerService customerService = new CustomerServiceImpl();
    private final BusinessRecordService recordService = new BusinessRecordServiceImpl();
    private final DailyStatService statService = new DailyStatServiceImpl();
    // 全局流水号：用 currentTimeMillis 作为起始值，即使重启也不会与历史数据碰撞
    private final AtomicLong globalSerial = new AtomicLong(System.currentTimeMillis());
    private final Map<Integer, WindowStatusInfo> windowStatusMap = new ConcurrentHashMap<>();
    private volatile boolean isRunning = true;

    public QueueMachineServiceImpl() {
        for (int i = 1; i <= 6; i++) {
            windowStatusMap.put(i, new WindowStatusInfo(i, "无", false));
        }
    }

    @Override
    public Customer generateNumber(BusinessTypeEnum type) {
        if (!isRunning) return null;

        // 流水号 = 时间戳毫秒 + 原子自增序号，彻底杜绝多线程碰撞
        // System.currentTimeMillis() 线程安全，AtomicLong 线程安全
        String serial = System.currentTimeMillis() + "-" + globalSerial.getAndIncrement();

        // 生成展示号 A001 B001 V001
        String showNo;
        switch (type) {
            case NORMAL:
                showNo = String.format("A%03d", normalSeq.incrementAndGet());
                break;
            case SPECIAL:
                showNo = String.format("B%03d", specialSeq.incrementAndGet());
                break;
            case VIP:
                showNo = String.format("V%03d", vipSeq.incrementAndGet());
                break;
            default:
                return null;
        }

        // 封装客户对象
        Customer customer = new Customer();
        customer.setCustomerSerial(serial);
        customer.setShowNo(showNo);
        customer.setBusinessType(type);
        customer.setGetNoTime(new Date());

        // 存入数据库（失败则不入队，避免后续FK违规）
        if (!customerService.addCustomer(customer)) {
            LogUtil.warn("客户入库失败，丢弃: " + showNo);
            return null;
        }
        // 加入内存对应队列
        getQueueByType(type).offer(customer);
        return customer;
    }

    @Override
    public Customer callNumber(int windowId) {
        Customer target;

        if (windowId >= 1 && windowId <= 4) {
            // 普通窗口(1-4)：优先普通 → 特殊 → VIP
            target = tryTakePriority(normalQueue, specialQueue, vipQueue);
        } else if (windowId == 5) {
            // 特殊窗口(5)：优先特殊 → VIP → 普通
            target = tryTakePriority(specialQueue, vipQueue, normalQueue);
        } else if (windowId == 6) {
            // VIP窗口(6)：优先VIP → 特殊 → 普通
            target = tryTakePriority(vipQueue, specialQueue, normalQueue);
        } else {
            return null;
        }

        if (target != null) {
            String voiceText = "请" + target.getShowNo() + "号用户到第" + windowId + "窗口办理业务";
            VoiceUtil.speak(voiceText);
        }
        return target;
    }

    /**
     * 按优先级依次尝试从三个队列中非阻塞取出客户
     * 全部为空时立即返回null，避免窗口线程因阻塞而闲置
     */
    private Customer tryTakePriority(LinkedBlockingQueue<Customer> priority,
                                     LinkedBlockingQueue<Customer> secondary,
                                     LinkedBlockingQueue<Customer> tertiary) {
        Customer target = priority.poll();
        if (target != null) {
            return target;
        }

        target = secondary.poll();
        if (target != null) {
            return target;
        }

        return tertiary.poll();
    }

    @Override
    public LinkedBlockingQueue<Customer> getQueueByType(BusinessTypeEnum type) {
        switch (type) {
            case NORMAL:
                return normalQueue;
            case SPECIAL:
                return specialQueue;
            case VIP:
                return vipQueue;
            default:
                throw new RuntimeException("未知业务类型");
        }
    }

    @Override
    public void finishService(int windowId, Customer customer, int serviceSecond) {
        Date now = new Date();

        // 累加已服务计数
        switch (customer.getBusinessType()) {
            case NORMAL:
                normalServed.incrementAndGet();
                break;
            case SPECIAL:
                specialServed.incrementAndGet();
                break;
            case VIP:
                vipServed.incrementAndGet();
                break;
        }

        // 组装业务记录
        BusinessRecord record = new BusinessRecord();
        record.setWindowId(windowId);
        record.setCustomerSerial(customer.getCustomerSerial());
        record.setServiceDuration(serviceSecond);
        // callTime 回推为服务开始时间，finishTime 为实际完成时间
        record.setCallTime(new Date(now.getTime() - serviceSecond * 1000L));
        record.setFinishTime(now);
        record.setRecordDate(new Date());
        recordService.addBusinessRecord(record);
        statService.refreshTodayStat();
    }

    @Override
    public void stopGenerate() {
        this.isRunning = false;
    }

    @Override
    public void startGenerate() {
        this.isRunning = true;
        // 重置展示号计数器（A001/B001/V001 归零）
        normalSeq.set(0);
        specialSeq.set(0);
        vipSeq.set(0);
        // 流水号重置到当前时间戳，确保不与历史数据碰撞
        globalSerial.set(System.currentTimeMillis());
        // 重置已服务计数器
        normalServed.set(0);
        specialServed.set(0);
        vipServed.set(0);
        // 清空三大队列
        normalQueue.clear();
        specialQueue.clear();
        vipQueue.clear();
    }

    @Override
    public void resumeGenerate() {
        this.isRunning = true;
    }

    @Override
    public void updateWindowStatus(int windowId, String customerNo, boolean isBusy) {
        windowStatusMap.put(windowId, new WindowStatusInfo(windowId, customerNo, isBusy));
    }

    @Override
    public Map<Integer, WindowStatusInfo> getAllWindowStatus() {
        return windowStatusMap;
    }

    @Override
    public ServedCounts getServedCounts() {
        return new ServedCounts(normalServed.get(), specialServed.get(), vipServed.get());
    }
}
