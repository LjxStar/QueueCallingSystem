package dao;

import utils.DBUtil;
import utils.LogUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

/**
 * 基础 DAO：所有方法使用局部变量，线程安全
 */
public class BaseDao {

    /**
     * 获取数据库连接
     */
    protected Connection getConnection() throws SQLException {
        return DBUtil.getConnection();
    }

    /**
     * 通用增删改（局部变量，多线程安全）
     */
    protected int executeUpdate(String sql, Object... params) {
        Connection conn = null;
        PreparedStatement pstmt = null;
        try {
            conn = getConnection();
            pstmt = conn.prepareStatement(sql);
            for (int i = 0; i < params.length; i++) {
                pstmt.setObject(i + 1, params[i]);
            }
            return pstmt.executeUpdate();
        } catch (SQLException e) {
            LogUtil.error("executeUpdate失败: " + sql, e);
            return 0;
        } finally {
            DBUtil.close(conn, pstmt);
        }
    }
}
