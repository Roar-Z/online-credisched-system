package com.course.dao;

import com.course.entity.OperationLog;
import com.course.entity.User;
import com.course.util.DBUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 操作日志数据访问层（增强功能：系统可追溯性与安全性）
 * 日志表最多保留最近 MAX_ROWS 条记录，写入后自动清理更早的日志。
 */
public class OperationLogDao {

    /** 操作日志最多保留条数 */
    public static final int MAX_ROWS = 150;

    /**
     * 记录一次敏感操作。
     * 姓名做快照写入，避免后续用户改名导致历史日志失真。
     * 写入成功后自动裁剪超出 MAX_ROWS 的最旧日志。
     */
    public boolean write(User user, String action, String target, String detail, String ip) {
        if (user == null) {
            return false;
        }
        String sql = "INSERT INTO operation_log " +
                     "(username, realname, action, target, detail, ip) " +
                     "VALUES (?, ?, ?, ?, ?, ?)";
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, user.getUsername());
            ps.setString(2, user.getRealname());
            ps.setString(3, action);
            ps.setString(4, target == null ? "" : target);
            ps.setString(5, detail == null ? "" : detail);
            ps.setString(6, ip == null ? "" : ip);
            boolean ok = ps.executeUpdate() > 0;
            DBUtil.close(ps, null);
            ps = null;
            if (ok) {
                trimOld(conn);
            }
            return ok;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        } finally {
            DBUtil.close(ps, conn);
        }
    }

    /** 仅保留最近 MAX_ROWS 条日志，删除更早的记录 */
    private void trimOld(Connection conn) throws SQLException {
        String sql = "DELETE FROM operation_log " +
                     "WHERE id NOT IN (" +
                     "  SELECT id FROM (" +
                     "    SELECT id FROM operation_log ORDER BY id DESC LIMIT " + MAX_ROWS +
                     "  ) keep_rows" +
                     ")";
        PreparedStatement ps = null;
        try {
            ps = conn.prepareStatement(sql);
            ps.executeUpdate();
        } finally {
            DBUtil.close(ps, null);
        }
    }

    /** 当前筛选条件下的日志总条数；ALL 表示不筛选 */
    public int count(String actionFilter) {
        String filter = actionFilter == null ? "ALL" : actionFilter;
        String sql = "SELECT COUNT(*) FROM operation_log WHERE (? = 'ALL' OR action = ?)";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, filter);
            ps.setString(2, filter);
            rs = ps.executeQuery();
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return 0;
    }

    /** 分页查询日志（按编号倒序），可按操作类型筛选；ALL 表示不筛选 */
    public List<OperationLog> findPage(String actionFilter, int page, int pageSize) {
        String filter = actionFilter == null ? "ALL" : actionFilter;
        int safeSize = pageSize <= 0 ? 10 : pageSize;
        int safePage = page < 1 ? 1 : page;
        int offset = (safePage - 1) * safeSize;
        String sql =
            "SELECT id, username, realname, action, target, detail, ip, " +
            "       DATE_FORMAT(operate_time, '%Y-%m-%d %H:%i') AS operate_time " +
            "FROM operation_log " +
            "WHERE (? = 'ALL' OR action = ?) " +
            "ORDER BY id DESC LIMIT ?, ?";

        List<OperationLog> list = new ArrayList<>();
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, filter);
            ps.setString(2, filter);
            ps.setInt(3, offset);
            ps.setInt(4, safeSize);
            rs = ps.executeQuery();
            while (rs.next()) {
                OperationLog log = new OperationLog();
                log.setId(rs.getLong("id"));
                log.setUsername(rs.getString("username"));
                log.setRealname(rs.getString("realname"));
                log.setAction(rs.getString("action"));
                log.setTarget(rs.getString("target"));
                log.setDetail(rs.getString("detail"));
                log.setIp(rs.getString("ip"));
                log.setOperateTime(rs.getString("operate_time"));
                list.add(log);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return list;
    }

    /** 批量删除指定编号的日志，返回实际删除条数 */
    public int deleteByIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return 0;
        }
        StringBuilder sql = new StringBuilder("DELETE FROM operation_log WHERE id IN (");
        for (int i = 0; i < ids.size(); i++) {
            sql.append(i == 0 ? "?" : ",?");
        }
        sql.append(")");
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql.toString());
            for (int i = 0; i < ids.size(); i++) {
                ps.setLong(i + 1, ids.get(i));
            }
            return ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
            return 0;
        } finally {
            DBUtil.close(ps, conn);
        }
    }

    /** 清空全部日志，返回删除条数 */
    public int clearAll() {
        Connection conn = null;
        Statement st = null;
        try {
            conn = DBUtil.getConnection();
            st = conn.createStatement();
            return st.executeUpdate("DELETE FROM operation_log");
        } catch (SQLException e) {
            e.printStackTrace();
            return 0;
        } finally {
            DBUtil.close(st, conn);
        }
    }

    /** 日志概览：总条数、今日条数、高危操作条数（删除类操作与重置密码类操作） */
    public Map<String, Integer> getSummary() {
        Map<String, Integer> map = new HashMap<>();
        map.put("total", 0);
        map.put("today", 0);
        map.put("risky", 0);

        String sql =
            "SELECT COUNT(*) AS total, " +
            "       IFNULL(SUM(CASE WHEN DATE(operate_time) = CURDATE() THEN 1 ELSE 0 END), 0) AS today, " +
            "       IFNULL(SUM(CASE WHEN action LIKE 'DELETE%' OR action IN ('RESET_PASSWORD', 'BATCH_RESET') THEN 1 ELSE 0 END), 0) AS risky " +
            "FROM operation_log";

        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            rs = ps.executeQuery();
            if (rs.next()) {
                map.put("total", rs.getInt("total"));
                map.put("today", rs.getInt("today"));
                map.put("risky", rs.getInt("risky"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return map;
    }
}
