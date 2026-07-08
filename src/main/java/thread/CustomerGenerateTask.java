package thread;

import model.Customer;
import model.enums.BusinessTypeEnum;
import service.QueueMachineService;
import utils.LogUtil;
import utils.QueueMachineSingleton;

/**
 * 定时生成客户任务，按业务类型分别以不同间隔调度
 * 普通:特殊:VIP = 6:3:1，通过不同生成间隔实现（每1秒/3秒/6秒各生成一个对应类型客户）
 */
public class CustomerGenerateTask implements Runnable {
    private final QueueMachineService machine;
    private final BusinessTypeEnum type;

    /**
     * @param type 指定此任务生成的客户业务类型
     */
    public CustomerGenerateTask(BusinessTypeEnum type) {
        this.machine = QueueMachineSingleton.getInstance();
        this.type = type;
    }

    @Override
    public void run() {
        Customer customer = machine.generateNumber(type);
        if (customer != null) {
            LogUtil.info("新客户取号成功：" + customer.getShowNo() + " 类型：" + type.getDbValue());
        }
    }
}
