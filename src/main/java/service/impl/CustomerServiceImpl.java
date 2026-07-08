package service.impl;

import dao.CustomerDao;
import model.Customer;
import model.enums.BusinessTypeEnum;
import service.CustomerService;

import java.util.List;

public class CustomerServiceImpl implements CustomerService {
    // 依赖DAO
    private final CustomerDao customerDao = new CustomerDao();

    @Override
    public boolean addCustomer(Customer customer) {
        int rows = customerDao.insert(customer);
        return rows > 0;
    }

    @Override
    public Customer getCustomerBySerial(String serial) {
        return customerDao.findBySerial(serial);
    }

    @Override
    public List<Customer> listTodayCustomerByType(BusinessTypeEnum type) {
        return customerDao.listByType(type.getDbValue());
    }
}