package dao;

import model.DailyStat;
import utils.DBUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * 每日统计 DAO：全部方法使用局部变量，线程安全
 */
public class DailyStatDao extends BaseDao {

    /**
     * 根据日期查询统计记录
     */
    public DailyStat findByDate(String date) {
        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;
        try {
            conn = getConnection();
            pstmt = conn.prepareStatement("SELECT * FROM daily_stat WHERE stat_date = ?");
            pstmt.setString(1, date);
            rs = pstmt.executeQuery();
            if (rs.next()) {
                DailyStat stat = new DailyStat();
                stat.setStatId(rs.getInt("stat_id"));
                stat.setStatDate(rs.getDate("stat_date"));
                stat.setTotalCount(rs.getInt("total_count"));
                stat.setNormalCount(rs.getInt("normal_count"));
                stat.setSpecialCount(rs.getInt("special_count"));
                stat.setVipCount(rs.getInt("vip_count"));
                stat.setUpdateTime(rs.getTimestamp("update_time"));
                return stat;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(conn, pstmt, rs);
        }
        return null;
    }

    /**
     * 新增当日统计
     */
    public int insert(DailyStat stat) {
        String sql = "INSERT INTO daily_stat(stat_date,total_count,normal_count,special_count,vip_count) VALUES (?,?,?,?,?)";
        return executeUpdate(sql,
                stat.getStatDate(),
                stat.getTotalCount(),
                stat.getNormalCount(),
                stat.getSpecialCount(),
                stat.getVipCount()
        );
    }

    /**
     * 更新当日统计数据
     */
    public int update(DailyStat stat) {
        String sql = "UPDATE daily_stat SET total_count=?,normal_count=?,special_count=?,vip_count=? WHERE stat_date=?";
        return executeUpdate(sql,
                stat.getTotalCount(),
                stat.getNormalCount(),
                stat.getSpecialCount(),
                stat.getVipCount(),
                stat.getStatDate()
        );
    }
}
