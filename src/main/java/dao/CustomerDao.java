package dao;

import model.Customer;
import model.enums.BusinessTypeEnum;
import utils.DBUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * 客户取号 DAO：全部方法使用局部变量，线程安全
 */
public class CustomerDao extends BaseDao {

    /**
     * 新增客户取号记录
     */
    public int insert(Customer customer) {
        String sql = "INSERT INTO customer(customer_serial,show_no,business_type,get_no_time) VALUES (?,?,?,?)";
        return executeUpdate(sql,
                customer.getCustomerSerial(),
                customer.getShowNo(),
                customer.getBusinessType().getDbValue(),
                customer.getGetNoTime()
        );
    }

    /**
     * 根据流水号查询客户
     */
    public Customer findBySerial(String serial) {
        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;
        try {
            conn = getConnection();
            pstmt = conn.prepareStatement("SELECT * FROM customer WHERE customer_serial = ?");
            pstmt.setString(1, serial);
            rs = pstmt.executeQuery();
            if (rs.next()) {
                Customer cust = new Customer();
                cust.setCustomerSerial(rs.getString("customer_serial"));
                cust.setShowNo(rs.getString("show_no"));
                cust.setBusinessType(BusinessTypeEnum.getByDbValue(rs.getString("business_type")));
                cust.setGetNoTime(rs.getTimestamp("get_no_time"));
                return cust;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(conn, pstmt, rs);
        }
        return null;
    }

    /**
     * 根据业务类型查询当日所有排队客户
     */
    public List<Customer> listByType(String type) {
        List<Customer> list = new ArrayList<>();
        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;
        try {
            conn = getConnection();
            pstmt = conn.prepareStatement(
                    "SELECT * FROM customer WHERE business_type = ? AND DATE(get_no_time) = CURDATE() ORDER BY get_no_time ASC");
            pstmt.setString(1, type);
            rs = pstmt.executeQuery();
            while (rs.next()) {
                Customer c = new Customer();
                c.setCustomerSerial(rs.getString("customer_serial"));
                c.setShowNo(rs.getString("show_no"));
                c.setBusinessType(BusinessTypeEnum.getByDbValue(rs.getString("business_type")));
                c.setGetNoTime(rs.getTimestamp("get_no_time"));
                list.add(c);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(conn, pstmt, rs);
        }
        return list;
    }
}
