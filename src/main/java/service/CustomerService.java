package service;

import model.Customer;
import model.enums.BusinessTypeEnum;

import java.util.List;

public interface CustomerService {
    // 保存取号客户
    boolean addCustomer(Customer customer);

    // 根据流水号查询客户
    Customer getCustomerBySerial(String serial);

    // 根据业务类型获取今日排队列表
    List<Customer> listTodayCustomerByType(BusinessTypeEnum type);
}