package utils;

import service.QueueMachineService;
import service.impl.QueueMachineServiceImpl;

/**
 * 单例模式 全局唯一叫号机实例
 * 对应PPT单例模式知识点
 */
public class QueueMachineSingleton {
    // 私有静态唯一实例
    private static final QueueMachineService instance = new QueueMachineServiceImpl();

    // 私有构造，禁止外部new
    private QueueMachineSingleton() {
    }

    // 对外获取全局唯一叫号机
    public static QueueMachineService getInstance() {
        return instance;
    }
}