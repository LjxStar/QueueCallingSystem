package dao;

import model.BusinessRecord;
import utils.DBUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * 业务办理记录 DAO：全部方法使用局部变量，线程安全
 */
public class BusinessRecordDao extends BaseDao {

    /**
     * 新增业务办理记录
     */
    public int insert(BusinessRecord record) {
        String sql = "INSERT INTO business_record(window_id,customer_serial,service_duration,call_time,finish_time,record_date) VALUES (?,?,?,?,?,?)";
        return executeUpdate(sql,
                record.getWindowId(),
                record.getCustomerSerial(),
                record.getServiceDuration(),
                record.getCallTime(),
                record.getFinishTime(),
                record.getRecordDate()
        );
    }

    /**
     * 根据日期查询当日所有业务记录
     */
    public List<BusinessRecord> listByDate(String date) {
        List<BusinessRecord> list = new ArrayList<>();
        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;
        try {
            conn = getConnection();
            pstmt = conn.prepareStatement("SELECT * FROM business_record WHERE record_date = ? ORDER BY call_time ASC");
            pstmt.setString(1, date);
            rs = pstmt.executeQuery();
            while (rs.next()) {
                BusinessRecord br = new BusinessRecord();
                br.setBusinessId(rs.getLong("business_id"));
                br.setWindowId(rs.getInt("window_id"));
                br.setCustomerSerial(rs.getString("customer_serial"));
                br.setServiceDuration(rs.getInt("service_duration"));
                br.setCallTime(rs.getTimestamp("call_time"));
                br.setFinishTime(rs.getTimestamp("finish_time"));
                br.setRecordDate(rs.getDate("record_date"));
                list.add(br);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(conn, pstmt, rs);
        }
        return list;
    }

    /**
     * 统计当日各类客户办理数量（供DailyStat使用）
     */
    public int countByTypeAndDate(String businessType, String recordDate) {
        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;
        try {
            conn = getConnection();
            String sql = "SELECT COUNT(DISTINCT cr.customer_serial) cnt " +
                    "FROM business_record br " +
                    "LEFT JOIN customer cr ON br.customer_serial = cr.customer_serial " +
                    "WHERE br.record_date = ? AND cr.business_type = ?";
            pstmt = conn.prepareStatement(sql);
            pstmt.setString(1, recordDate);
            pstmt.setString(2, businessType);
            rs = pstmt.executeQuery();
            if (rs.next()) {
                return rs.getInt("cnt");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(conn, pstmt, rs);
        }
        return 0;
    }
}
